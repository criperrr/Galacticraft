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

package dev.galacticraft.mod.client.disaster;

import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.mod.disaster.GCDisasters;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.particle.ScaleParticleType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Heightmap-occluded, {@link ParticleStatus}-adaptive particle spawner for the 6 core planetary disasters.
 * Guarantees weather particles never spawn under roofs or inside sealed habitats, while spawning
 * authentic ceiling dust indoors during tectonic quakes.
 */
@Environment(EnvType.CLIENT)
public final class DisasterParticleSpawner {
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();

    private DisasterParticleSpawner() {
    }

    public static void tick(
            @NotNull Minecraft mc,
            @NotNull ClientLevel level,
            @NotNull LocalPlayer player,
            @Nullable DisasterSyncPayload data,
            @NotNull DisasterVisualProfile profile,
            float intensity,
            float shelterFactor
    ) {
        if (data == null || !data.hasDisaster() || intensity <= 0.04F) {
            return;
        }
        float budgetScale = switch (mc.options.particles().get()) {
            case ALL -> 1.0F;
            case DECREASED -> 0.45F;
            case MINIMAL -> 0.15F;
        };
        if (budgetScale <= 0.0F) {
            return;
        }

        ResourceLocation id = data.disasterId();
        ResourceLocation sky = data.skyEffectId();
        RandomSource rng = level.random;
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        double wx = ClientDisasterAtmosphere.getWindVelX() * 0.36D;
        double wz = ClientDisasterAtmosphere.getWindVelZ() * 0.36D;

        if (id.equals(GCDisasters.DUST_ELECTROSTATIC_STORM.location()) || sky.equals(GCDisasters.SKY_DUST_STORM)) {
            int count = Math.max(1, Math.round(14 * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                double sx = px + (rng.nextDouble() - 0.5D) * 26.0D - wx * 10.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 26.0D - wz * 10.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                // Layer 1: ground saltation near surface; Layer 2: mid-air suspended dust blanket
                double sy = (i % 3 == 0) ? (surfY + 0.35D + rng.nextDouble() * 1.4D) : Math.max(surfY + 0.4D, py + rng.nextDouble() * 8.5D);
                if (sy < surfY) {
                    continue;
                }
                level.addParticle(GCParticleTypes.DUST_STORM_MOTE, sx, sy, sz, wx, (rng.nextDouble() - 0.35D) * 0.04D, wz);
            }
            // Occasional dry Martian electrostatic static sparks
            if (DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE && rng.nextFloat() < 0.25F * intensity * budgetScale) {
                double sx = px + (rng.nextDouble() - 0.5D) * 18.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 18.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (level.hasChunk(bx >> 4, bz >> 4)) {
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    level.addParticle(GCParticleTypes.PLASMA_SPARK, sx, surfY + 0.5D + rng.nextDouble() * 3.5D, sz, wx * 0.5D, 0.05D, wz * 0.5D);
                }
            }
        } else if (id.equals(GCDisasters.CRYOGENIC_COLD_WAVE.location()) || sky.equals(GCDisasters.SKY_CRYO_WAVE)) {
            int count = Math.max(1, Math.round(14 * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                double sx = px + (rng.nextDouble() - 0.5D) * 24.0D - wx * 8.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 24.0D - wz * 8.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = Math.max(surfY + 0.5D, py + 1.0D + rng.nextDouble() * 9.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addParticle(GCParticleTypes.CRYO_SQUALL_CRYSTAL, sx, sy, sz, wx * 0.85D, -0.06D - rng.nextDouble() * 0.05D, wz * 0.85D);
            }
        } else if (id.equals(GCDisasters.ACID_RAIN_CORROSIVE_FOG.location()) || sky.equals(GCDisasters.SKY_ACID_STORM)) {
            int count = Math.max(1, Math.round(16 * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                double sx = px + (rng.nextDouble() - 0.5D) * 24.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 24.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = Math.max(surfY + 1.0D, py + 4.0D + rng.nextDouble() * 10.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addParticle(GCParticleTypes.ACID_RAIN_STREAK, sx, sy, sz, wx * 0.45D, -0.45D - rng.nextDouble() * 0.15D, wz * 0.45D);
                // Virga / sizzling acid vapor puff rising off hot ground
                if (i < 2 && rng.nextFloat() < 0.35F) {
                    level.addParticle(new ScaleParticleType(GCParticleTypes.ACID_VAPOR_PARTICLE, 0.9F), sx, surfY + 0.15D, sz, 0.0D, 0.04D, 0.0D);
                }
            }
        } else if (id.equals(GCDisasters.SOLAR_CME_STORM.location()) || sky.equals(GCDisasters.SKY_SOLAR_CME)) {
            if (rng.nextFloat() < 0.65F * intensity * budgetScale) {
                int count = Math.max(1, Math.round(4 * intensity * budgetScale));
                for (int i = 0; i < count; i++) {
                    double sx = px + (rng.nextDouble() - 0.5D) * 22.0D;
                    double sz = pz + (rng.nextDouble() - 0.5D) * 22.0D;
                    int bx = Mth.floor(sx);
                    int bz = Mth.floor(sz);
                    if (!level.hasChunk(bx >> 4, bz >> 4)) {
                        continue;
                    }
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    double sy = Math.max(surfY + 0.4D, py + 0.5D + rng.nextDouble() * 7.0D);
                    level.addParticle(GCParticleTypes.PLASMA_SPARK, sx, sy, sz, (rng.nextDouble() - 0.5D) * 0.04D, 0.06D + rng.nextDouble() * 0.04D, (rng.nextDouble() - 0.5D) * 0.04D);
                }
            }
        } else if (id.equals(GCDisasters.PLANETARY_QUAKE.location()) || sky.equals(GCDisasters.SKY_QUAKE)) {
            float seismic = DisasterCameraShake.computeSeismicWaveEnvelope(data.elapsedActiveTicks(), data.shakeIntensity());
            int count = Math.max(1, Math.round(8 * intensity * Math.max(0.25F, seismic) * budgetScale));
            for (int i = 0; i < count; i++) {
                double sx = px + (rng.nextDouble() - 0.5D) * 18.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 18.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                if (shelterFactor > 0.45F) {
                    // Indoors/underground: locate ceiling block up to 6 blocks above and drop fine ceiling dust
                    int baseY = Mth.floor(player.getEyeY());
                    for (int dy = 1; dy <= 6; dy++) {
                        SCRATCH_POS.set(bx, baseY + dy, bz);
                        if (!level.getBlockState(SCRATCH_POS).isAir()) {
                            level.addParticle(GCParticleTypes.CEILING_DUST, sx, baseY + dy - 0.08D, sz,
                                    (rng.nextDouble() - 0.5D) * 0.02D, -0.06D, (rng.nextDouble() - 0.5D) * 0.02D);
                            break;
                        }
                    }
                } else {
                    // Outdoors: loft surface regolith dust directly from the shaking ground
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    level.addParticle(GCParticleTypes.DUST_STORM_MOTE, sx, surfY + 0.15D, sz,
                            (rng.nextDouble() - 0.5D) * 0.06D, 0.08D + rng.nextDouble() * 0.07D, (rng.nextDouble() - 0.5D) * 0.06D);
                }
            }
        }
    }
}
