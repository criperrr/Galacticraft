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
import dev.galacticraft.mod.disaster.DisasterIntensityCategory;
import dev.galacticraft.mod.disaster.DisasterWaveMath;
import dev.galacticraft.mod.disaster.GCDisasters;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import dev.galacticraft.mod.particle.GCParticleTypes;
import dev.galacticraft.mod.particle.ScaleParticleType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Heightmap-occluded, {@code ParticleStatus}-adaptive, {@code CAT I..IV}-scaled particle spawner for
 * the 6 core planetary disasters. Guarantees weather particles never spawn under glass/solid roofs
 * or inside sealed habitats, keeps large dust motes clear of the camera lens, and spawns authentic
 * real-block seismic debris during tectonic quakes.
 */
@Environment(EnvType.CLIENT)
public final class DisasterParticleSpawner {
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();
    private static final ScaleParticleType ACID_VAPOR_SCALED = new ScaleParticleType(GCParticleTypes.ACID_VAPOR_PARTICLE, 0.95F);

    private DisasterParticleSpawner() {
    }

    public static void tick(
            @NotNull Minecraft mc,
            @NotNull ClientLevel level,
            @NotNull LocalPlayer player,
            @Nullable DisasterSyncPayload data,
            @NotNull DisasterVisualProfile profile,
            float intensity,
            float intensityScale,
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
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(intensityScale);
        RandomSource rng = level.random;
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();
        double wx = ClientDisasterAtmosphere.getWindVelX() * 0.40D;
        double wz = ClientDisasterAtmosphere.getWindVelZ() * 0.40D;

        // Scale weather particle coverage dynamically with the player's render distance (up to 112m at 16 chunks)
        int renderChunks = Math.max(4, mc.options.getEffectiveRenderDistance());
        double particleMaxDist = Mth.clamp(renderChunks * 7.0D, 36.0D, 112.0D);
        float densityBoost = Mth.clamp((float) (particleMaxDist / 48.0D), 0.85F, 1.85F);

        if (id.equals(GCDisasters.DUST_ELECTROSTATIC_STORM.location()) || sky.equals(GCDisasters.SKY_DUST_STORM)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 54;
                case CAT_III -> 42;
                case CAT_II -> 32;
                case CAT_I -> 20;
            };
            int count = Math.max(2, Math.round(baseCount * densityBoost * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                // Uniform wide circular field scaled to render distance so dust fills the whole horizon evenly
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = 3.5D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 3.5D);
                double sx = px + Math.cos(ang) * dist - wx * 8.0D;
                double sz = pz + Math.sin(ang) * dist - wz * 8.0D;
                double dx = sx - px;
                double dz = sz - pz;
                if (dx * dx + dz * dz < 12.25D) {
                    continue;
                }
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = (i % 2 == 0)
                        ? (surfY + 0.25D + rng.nextDouble() * 2.2D)
                        : Math.max(surfY + 0.5D, py + rng.nextDouble() * 14.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(GCParticleTypes.DUST_STORM_MOTE, false, sx, sy, sz, wx, (rng.nextDouble() - 0.35D) * 0.04D, wz);
            }
            if (DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE && rng.nextFloat() < 0.28F * intensity * intensityScale * budgetScale) {
                double sx = px + (rng.nextDouble() - 0.5D) * Math.min(96.0D, particleMaxDist);
                double sz = pz + (rng.nextDouble() - 0.5D) * Math.min(96.0D, particleMaxDist);
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (level.hasChunk(bx >> 4, bz >> 4)) {
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    level.addAlwaysVisibleParticle(GCParticleTypes.PLASMA_SPARK, false, sx, surfY + 0.5D + rng.nextDouble() * 3.5D, sz, wx * 0.5D, 0.06D, wz * 0.5D);
                }
            }
        } else if (id.equals(GCDisasters.CRYOGENIC_COLD_WAVE.location()) || sky.equals(GCDisasters.SKY_CRYO_WAVE)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 84;
                case CAT_III -> 64;
                case CAT_II -> 46;
                case CAT_I -> 28;
            };
            int count = Math.max(3, Math.round(baseCount * densityBoost * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                // Uniform wide circular blizzard field scaled to render distance (up to 112m at 16 chunks!)
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = 2.6D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 2.6D);
                double sx = px + Math.cos(ang) * dist - wx * 8.0D;
                double sz = pz + Math.sin(ang) * dist - wz * 8.0D;
                double dx = sx - px;
                double dz = sz - pz;
                if (dx * dx + dz * dz < 6.76D) {
                    continue;
                }
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = (i % 3 == 0)
                        ? (surfY + 0.35D + rng.nextDouble() * 3.0D)
                        : Math.max(surfY + 0.5D, py + 0.5D + rng.nextDouble() * 16.0D);
                if (sy >= surfY) {
                    level.addAlwaysVisibleParticle(
                            GCParticleTypes.CRYO_SQUALL_CRYSTAL,
                            false,
                            sx, sy, sz,
                            wx * (0.95D + rng.nextDouble() * 0.25D),
                            -0.05D - rng.nextDouble() * 0.06D,
                            wz * (0.95D + rng.nextDouble() * 0.25D)
                    );
                }
            }
        } else if (id.equals(GCDisasters.ACID_RAIN_CORROSIVE_FOG.location()) || sky.equals(GCDisasters.SKY_ACID_STORM)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 80;
                case CAT_III -> 62;
                case CAT_II -> 44;
                case CAT_I -> 26;
            };
            int count = Math.max(3, Math.round(baseCount * densityBoost * intensity * budgetScale));
            int vaporCount = switch (cat) {
                case CAT_IV -> 12;
                case CAT_III -> 8;
                case CAT_II -> 6;
                case CAT_I -> 3;
            };
            for (int i = 0; i < count; i++) {
                // Uniform wide acid downpour scaled to render distance
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = 2.2D + Math.sqrt(rng.nextDouble()) * Math.max(22.0D, particleMaxDist * 0.90D - 2.2D);
                double sx = px + Math.cos(ang) * dist;
                double sz = pz + Math.sin(ang) * dist;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = Math.max(surfY + 1.0D, py + 3.5D + rng.nextDouble() * 12.5D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(GCParticleTypes.ACID_RAIN_STREAK, false, sx, sy, sz, wx * 0.45D, -0.52D - rng.nextDouble() * 0.18D, wz * 0.45D);
                if (i < vaporCount && rng.nextFloat() < 0.55F) {
                    level.addAlwaysVisibleParticle(ACID_VAPOR_SCALED, false, sx, surfY + 0.15D, sz, 0.0D, 0.05D + rng.nextDouble() * 0.03D, 0.0D);
                }
            }
        } else if (id.equals(GCDisasters.SOLAR_CME_STORM.location()) || sky.equals(GCDisasters.SKY_SOLAR_CME)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 10;
                case CAT_III -> 7;
                case CAT_II -> 5;
                case CAT_I -> 3;
            };
            if (rng.nextFloat() < 0.75F * intensity * budgetScale) {
                int count = Math.max(1, Math.round(baseCount * intensity * budgetScale));
                for (int i = 0; i < count; i++) {
                    double sx = px + (rng.nextDouble() - 0.5D) * 22.0D;
                    double sz = pz + (rng.nextDouble() - 0.5D) * 22.0D;
                    int bx = Mth.floor(sx);
                    int bz = Mth.floor(sz);
                    if (!level.hasChunk(bx >> 4, bz >> 4)) {
                        continue;
                    }
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    double sy = Math.max(surfY + 0.4D, py + 0.5D + rng.nextDouble() * 7.5D);
                    level.addParticle(GCParticleTypes.PLASMA_SPARK, sx, sy, sz, (rng.nextDouble() - 0.5D) * 0.05D, 0.07D + rng.nextDouble() * 0.05D, (rng.nextDouble() - 0.5D) * 0.05D);
                }
            }
        } else if (id.equals(GCDisasters.PLANETARY_QUAKE.location()) || sky.equals(GCDisasters.SKY_QUAKE)) {
            float seismic = DisasterWaveMath.computeSeismicWaveEnvelope(
                    ClientDisasterAtmosphere.getLocalElapsedActiveTicks(),
                    data.shakeIntensity()
            );
            int baseCount = switch (cat) {
                case CAT_IV -> 18;
                case CAT_III -> 14;
                case CAT_II -> 10;
                case CAT_I -> 6;
            };
            int count = Math.max(1, Math.round(baseCount * intensity * Math.max(0.28F, seismic) * budgetScale));
            for (int i = 0; i < count; i++) {
                double sx = px + (rng.nextDouble() - 0.5D) * 18.0D;
                double sz = pz + (rng.nextDouble() - 0.5D) * 18.0D;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                if (shelterFactor > 0.45F) {
                    int baseY = Mth.floor(player.getEyeY());
                    for (int dy = 1; dy <= 6; dy++) {
                        SCRATCH_POS.set(bx, baseY + dy, bz);
                        BlockState ceilState = level.getBlockState(SCRATCH_POS);
                        if (!ceilState.isAir()) {
                            if (cat.tier() >= 3 && i % 3 == 0 && seismic > 0.40F) {
                                level.addParticle(
                                        new BlockParticleOption(ParticleTypes.BLOCK, ceilState),
                                        sx, baseY + dy - 0.12D, sz,
                                        (rng.nextDouble() - 0.5D) * 0.06D, -0.14D, (rng.nextDouble() - 0.5D) * 0.06D
                                );
                            } else {
                                level.addParticle(GCParticleTypes.CEILING_DUST, sx, baseY + dy - 0.08D, sz,
                                        (rng.nextDouble() - 0.5D) * 0.03D, -0.07D, (rng.nextDouble() - 0.5D) * 0.03D);
                            }
                            break;
                        }
                    }
                } else {
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    SCRATCH_POS.set(bx, surfY - 1, bz);
                    BlockState groundState = level.getBlockState(SCRATCH_POS);
                    if (cat.tier() >= 2 && seismic > 0.38F && !groundState.isAir() && i % 2 == 0) {
                        // Authentic seismic ground saltation: real rock/regolith crumbs bouncing off shaking ground!
                        level.addParticle(
                                new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                                sx, surfY + 0.12D, sz,
                                (rng.nextDouble() - 0.5D) * 0.14D,
                                0.14D + rng.nextDouble() * 0.18D * seismic,
                                (rng.nextDouble() - 0.5D) * 0.14D
                        );
                    } else {
                        level.addParticle(GCParticleTypes.DUST_STORM_MOTE, sx, surfY + 0.15D, sz,
                                (rng.nextDouble() - 0.5D) * 0.07D, 0.08D + rng.nextDouble() * 0.08D, (rng.nextDouble() - 0.5D) * 0.07D);
                    }
                }
            }
        }
    }
}
