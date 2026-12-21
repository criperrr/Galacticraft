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
                case CAT_IV -> 92;
                case CAT_III -> 66;
                case CAT_II -> 42;
                case CAT_I -> 22;
            };
            int count = Math.max(3, Math.round(baseCount * densityBoost * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer field: 60% dense near-mid immersion (3.5..28m) + 40% wide horizon veil (24..112m)
                boolean nearShell = (i % 5) < 3;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (3.5D + Math.sqrt(rng.nextDouble()) * 24.5D)
                        : (22.0D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 22.0D));
                double sx = px + Math.cos(ang) * dist - wx * (nearShell ? 5.0D : 9.0D);
                double sz = pz + Math.sin(ang) * dist - wz * (nearShell ? 5.0D : 9.0D);
                double dx = sx - px;
                double dz = sz - pz;
                if (dx * dx + dz * dz < 10.24D) {
                    continue;
                }
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = (i % 2 == 0)
                        ? (surfY + 0.20D + rng.nextDouble() * 3.2D)
                        : Math.max(surfY + 0.45D, py + rng.nextDouble() * 14.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(
                        GCParticleTypes.DUST_STORM_MOTE,
                        false,
                        sx, sy, sz,
                        wx * (1.15D + rng.nextDouble() * 0.35D),
                        (rng.nextDouble() - 0.35D) * 0.05D,
                        wz * (1.15D + rng.nextDouble() * 0.35D)
                );
            }
            if (DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE && rng.nextFloat() < 0.45F * intensity * intensityScale * budgetScale) {
                int sparks = cat == DisasterIntensityCategory.CAT_IV ? 3 : 1;
                for (int s = 0; s < sparks; s++) {
                    double sx = px + (rng.nextDouble() - 0.5D) * Math.min(72.0D, particleMaxDist);
                    double sz = pz + (rng.nextDouble() - 0.5D) * Math.min(72.0D, particleMaxDist);
                    int bx = Mth.floor(sx);
                    int bz = Mth.floor(sz);
                    if (level.hasChunk(bx >> 4, bz >> 4)) {
                        int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                        level.addAlwaysVisibleParticle(GCParticleTypes.PLASMA_SPARK, false, sx, surfY + 0.5D + rng.nextDouble() * 4.5D, sz, wx * 0.6D, 0.08D, wz * 0.6D);
                    }
                }
            }
        } else if (id.equals(GCDisasters.CRYOGENIC_COLD_WAVE.location()) || sky.equals(GCDisasters.SKY_CRYO_WAVE)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 132;
                case CAT_III -> 94;
                case CAT_II -> 60;
                case CAT_I -> 32;
            };
            int count = Math.max(4, Math.round(baseCount * densityBoost * intensity * budgetScale));
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer blizzard: 60% dense whipping snow near-mid (2.6..28m) + 40% wide valley squall (24..112m)
                boolean nearShell = (i % 5) < 3;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (2.6D + Math.sqrt(rng.nextDouble()) * 25.4D)
                        : (22.0D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 22.0D));
                double sx = px + Math.cos(ang) * dist - wx * (nearShell ? 5.5D : 9.0D);
                double sz = pz + Math.sin(ang) * dist - wz * (nearShell ? 5.5D : 9.0D);
                double dx = sx - px;
                double dz = sz - pz;
                if (dx * dx + dz * dz < 6.25D) {
                    continue;
                }
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = (i % 3 == 0)
                        ? (surfY + 0.30D + rng.nextDouble() * 3.5D)
                        : Math.max(surfY + 0.45D, py + 0.4D + rng.nextDouble() * 15.0D);
                if (sy >= surfY) {
                    level.addAlwaysVisibleParticle(
                            GCParticleTypes.CRYO_SQUALL_CRYSTAL,
                            false,
                            sx, sy, sz,
                            wx * (1.15D + rng.nextDouble() * 0.35D),
                            -0.06D - rng.nextDouble() * 0.08D,
                            wz * (1.15D + rng.nextDouble() * 0.35D)
                    );
                }
            }
        } else if (id.equals(GCDisasters.ACID_RAIN_CORROSIVE_FOG.location()) || sky.equals(GCDisasters.SKY_ACID_STORM)) {
            int baseCount = switch (cat) {
                case CAT_IV -> 124;
                case CAT_III -> 88;
                case CAT_II -> 56;
                case CAT_I -> 30;
            };
            int count = Math.max(4, Math.round(baseCount * densityBoost * intensity * budgetScale));
            int vaporCount = switch (cat) {
                case CAT_IV -> 18;
                case CAT_III -> 12;
                case CAT_II -> 8;
                case CAT_I -> 4;
            };
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer acid storm: 60% dense near downpour (2.2..26m) + 40% wide horizon rain (22..100m)
                boolean nearShell = (i % 5) < 3;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (2.2D + Math.sqrt(rng.nextDouble()) * 23.8D)
                        : (20.0D + Math.sqrt(rng.nextDouble()) * Math.max(22.0D, particleMaxDist * 0.90D - 20.0D));
                double sx = px + Math.cos(ang) * dist;
                double sz = pz + Math.sin(ang) * dist;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = Math.max(surfY + 1.0D, py + 3.0D + rng.nextDouble() * 13.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(GCParticleTypes.ACID_RAIN_STREAK, false, sx, sy, sz, wx * 0.55D, -0.58D - rng.nextDouble() * 0.22D, wz * 0.55D);
                if (i < vaporCount && rng.nextFloat() < 0.65F) {
                    level.addAlwaysVisibleParticle(ACID_VAPOR_SCALED, false, sx, surfY + 0.15D, sz, 0.0D, 0.06D + rng.nextDouble() * 0.04D, 0.0D);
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
