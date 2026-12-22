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
        DisasterPhase phase = DisasterPhase.byId(data.phaseOrdinal());
        boolean isActive = phase == DisasterPhase.ACTIVE;
        float norm = Mth.clamp((intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        // Suppress heavy rain/snow/quake precipitation during early WARNING; allow light precursors only in late WARNING
        float phaseScale = isActive ? 1.0F : Mth.clamp((intensity - 0.06F) * 2.4F, 0.0F, 0.22F);
        if (phaseScale <= 0.01F) {
            return;
        }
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
            float baseCount = Mth.lerp((float) Math.pow(norm, 1.25D), 22.0F, 134.0F);
            int count = Math.max(2, Math.round(baseCount * densityBoost * intensity * phaseScale * budgetScale));
            double nearSpan = Mth.lerp(norm, 26.0D, 17.0D);
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer field: 65% brutal near-mid wall + 35% wide horizon veil
                boolean nearShell = (i % 20) < 13;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (2.5D + Math.sqrt(rng.nextDouble()) * nearSpan)
                        : (18.0D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 18.0D));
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
                double sy = (i % 2 == 0)
                        ? (surfY + 0.15D + rng.nextDouble() * 3.5D)
                        : Math.max(surfY + 0.40D, py + rng.nextDouble() * 14.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(
                        GCParticleTypes.DUST_STORM_MOTE,
                        false,
                        sx, sy, sz,
                        wx * (1.20D + rng.nextDouble() * 0.40D),
                        (rng.nextDouble() - 0.35D) * 0.06D,
                        wz * (1.20D + rng.nextDouble() * 0.40D)
                );
            }
            if (isActive && rng.nextFloat() < (0.18F + 0.48F * norm) * intensity * budgetScale) {
                int sparks = 1 + Math.round(norm * 3.0F);
                for (int s = 0; s < sparks; s++) {
                    double sx = px + (rng.nextDouble() - 0.5D) * Math.min(64.0D, particleMaxDist);
                    double sz = pz + (rng.nextDouble() - 0.5D) * Math.min(64.0D, particleMaxDist);
                    int bx = Mth.floor(sx);
                    int bz = Mth.floor(sz);
                    if (level.hasChunk(bx >> 4, bz >> 4)) {
                        int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                        level.addAlwaysVisibleParticle(GCParticleTypes.PLASMA_SPARK, false, sx, surfY + 0.4D + rng.nextDouble() * 4.5D, sz, wx * 0.65D, 0.09D, wz * 0.65D);
                    }
                }
            }
        } else if (id.equals(GCDisasters.CRYOGENIC_COLD_WAVE.location()) || sky.equals(GCDisasters.SKY_CRYO_WAVE)) {
            float baseCount = Mth.lerp((float) Math.pow(norm, 1.25D), 28.0F, 172.0F);
            int count = Math.max(3, Math.round(baseCount * densityBoost * intensity * phaseScale * budgetScale));
            double nearSpan = Mth.lerp(norm, 26.0D, 18.0D);
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer blizzard: 65% fierce near-mid whiteout + 35% wide valley squall
                boolean nearShell = (i % 20) < 13;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (2.2D + Math.sqrt(rng.nextDouble()) * nearSpan)
                        : (18.0D + Math.sqrt(rng.nextDouble()) * Math.max(24.0D, particleMaxDist - 18.0D));
                double sx = px + Math.cos(ang) * dist - wx * (nearShell ? 6.0D : 9.0D);
                double sz = pz + Math.sin(ang) * dist - wz * (nearShell ? 6.0D : 9.0D);
                double dx = sx - px;
                double dz = sz - pz;
                if (dx * dx + dz * dz < 4.84D) {
                    continue;
                }
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = (i % 3 == 0)
                        ? (surfY + 0.25D + rng.nextDouble() * 3.5D)
                        : Math.max(surfY + 0.40D, py + 0.3D + rng.nextDouble() * 14.5D);
                if (sy >= surfY) {
                    level.addAlwaysVisibleParticle(
                            GCParticleTypes.CRYO_SQUALL_CRYSTAL,
                            false,
                            sx, sy, sz,
                            wx * (1.20D + rng.nextDouble() * 0.40D),
                            -0.07D - rng.nextDouble() * 0.09D,
                            wz * (1.20D + rng.nextDouble() * 0.40D)
                    );
                }
            }
        } else if (id.equals(GCDisasters.ACID_RAIN_CORROSIVE_FOG.location()) || sky.equals(GCDisasters.SKY_ACID_STORM)) {
            if (!isActive) {
                return;
            }
            float baseCount = Mth.lerp((float) Math.pow(norm, 1.25D), 28.0F, 160.0F);
            int count = Math.max(4, Math.round(baseCount * densityBoost * intensity * budgetScale));
            int vaporCount = Math.round(Mth.lerp(norm, 4.0F, 30.0F));
            double nearSpan = Mth.lerp(norm, 25.0D, 17.0D);
            for (int i = 0; i < count; i++) {
                // Stratified 2-layer acid downpour: 65% brutal near deluge + 35% wide horizon rain
                boolean nearShell = (i % 20) < 13;
                double ang = rng.nextDouble() * Math.PI * 2.0D;
                double dist = nearShell
                        ? (2.0D + Math.sqrt(rng.nextDouble()) * nearSpan)
                        : (18.0D + Math.sqrt(rng.nextDouble()) * Math.max(22.0D, particleMaxDist * 0.90D - 18.0D));
                double sx = px + Math.cos(ang) * dist;
                double sz = pz + Math.sin(ang) * dist;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = Math.max(surfY + 1.0D, py + 2.8D + rng.nextDouble() * 13.0D);
                if (sy < surfY) {
                    continue;
                }
                level.addAlwaysVisibleParticle(GCParticleTypes.ACID_RAIN_STREAK, false, sx, sy, sz, wx * 0.65D, -0.64D - rng.nextDouble() * 0.24D, wz * 0.65D);
                if (i < vaporCount && rng.nextFloat() < 0.72F) {
                    level.addAlwaysVisibleParticle(ACID_VAPOR_SCALED, false, sx, surfY + 0.15D, sz, 0.0D, 0.07D + rng.nextDouble() * 0.05D, 0.0D);
                }
            }
        } else if (id.equals(GCDisasters.SOLAR_CME_STORM.location()) || sky.equals(GCDisasters.SKY_SOLAR_CME)) {
            float baseCount = Mth.lerp(norm, 3.0F, 20.0F);
            if (rng.nextFloat() < (0.45F + 0.45F * norm) * intensity * budgetScale) {
                int count = Math.max(1, Math.round(baseCount * intensity * budgetScale));
                for (int i = 0; i < count; i++) {
                    double sx = px + (rng.nextDouble() - 0.5D) * 28.0D;
                    double sz = pz + (rng.nextDouble() - 0.5D) * 28.0D;
                    int bx = Mth.floor(sx);
                    int bz = Mth.floor(sz);
                    if (!level.hasChunk(bx >> 4, bz >> 4)) {
                        continue;
                    }
                    int surfY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
                    double sy = Math.max(surfY + 0.4D, py + 0.5D + rng.nextDouble() * 9.5D);
                    level.addParticle(GCParticleTypes.PLASMA_SPARK, sx, sy, sz, (rng.nextDouble() - 0.5D) * 0.07D, 0.09D + rng.nextDouble() * 0.06D, (rng.nextDouble() - 0.5D) * 0.07D);
                }
            }
        } else if (id.equals(GCDisasters.PLANETARY_QUAKE.location()) || sky.equals(GCDisasters.SKY_QUAKE)) {
            if (!isActive) {
                return;
            }
            float seismic = DisasterWaveMath.computeSeismicWaveEnvelope(
                    ClientDisasterAtmosphere.getLocalElapsedActiveTicks(),
                    data.shakeIntensity()
            );
            float baseCount = Mth.lerp(norm, 8.0F, 36.0F);
            int count = Math.max(1, Math.round(baseCount * intensity * Math.max(0.24F, seismic) * budgetScale));
            // Wider 42m outdoor saltation & dust field during S-wave peaks so quakes look dramatic across the terrain!
            double outdoorRadius = Mth.lerp(norm, 18.0D, 42.0D);
            for (int i = 0; i < count; i++) {
                double sx;
                double sz;
                if (shelterFactor > 0.45F) {
                    sx = px + (rng.nextDouble() - 0.5D) * 18.0D;
                    sz = pz + (rng.nextDouble() - 0.5D) * 18.0D;
                } else {
                    double ang = rng.nextDouble() * Math.PI * 2.0D;
                    double dist = 2.0D + Math.sqrt(rng.nextDouble()) * outdoorRadius;
                    sx = px + Math.cos(ang) * dist;
                    sz = pz + Math.sin(ang) * dist;
                }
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
                            if (seismic > 0.34F && rng.nextFloat() < (0.15F + 0.45F * norm)) {
                                level.addParticle(
                                        new BlockParticleOption(ParticleTypes.BLOCK, ceilState),
                                        sx, baseY + dy - 0.12D, sz,
                                        (rng.nextDouble() - 0.5D) * 0.07D, -0.15D, (rng.nextDouble() - 0.5D) * 0.07D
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
                    if (seismic > 0.30F && !groundState.isAir() && rng.nextFloat() < (0.25F + 0.45F * norm)) {
                        // Authentic seismic ground saltation: real rock/regolith crumbs bouncing off shaking ground!
                        level.addAlwaysVisibleParticle(
                                new BlockParticleOption(ParticleTypes.BLOCK, groundState),
                                false,
                                sx, surfY + 0.12D, sz,
                                (rng.nextDouble() - 0.5D) * 0.16D,
                                0.14D + rng.nextDouble() * 0.22D * seismic,
                                (rng.nextDouble() - 0.5D) * 0.16D
                        );
                    } else {
                        level.addAlwaysVisibleParticle(GCParticleTypes.DUST_STORM_MOTE, false, sx, surfY + 0.15D, sz,
                                (rng.nextDouble() - 0.5D) * 0.08D, 0.09D + rng.nextDouble() * 0.10D * seismic, (rng.nextDouble() - 0.5D) * 0.08D);
                    }
                }
            }
        }
    }
}
