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

package dev.galacticraft.mod.client.render.block.entity;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Zero-packet client-side sensory effects (thematic particles and subtle short-range operational
 * audio) for all six GC5 industrial metallurgy &amp; chemistry machines.
 *
 * <p>Callers invoke these helpers once per {@code gameTime} tick when a machine is actively
 * processing. Local coordinates follow canonical NORTH ({@code -Z} front) master space and are
 * accurately rotated into world space for all 4 horizontal facings.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialMachineClientEffects {
    private static final double MAX_EFFECT_DIST_SQ = 20.0 * 20.0;
    private static final Long2LongOpenHashMap LAST_TICK_BY_POS = new Long2LongOpenHashMap();

    static {
        LAST_TICK_BY_POS.defaultReturnValue(Long.MIN_VALUE);
    }

    private IndustrialMachineClientEffects() {
    }

    private static boolean shouldEmit(@NotNull Level level, @NotNull BlockPos pos, long gameTime) {
        if (!level.isClientSide) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return false;
        }
        long key = pos.asLong();
        if (LAST_TICK_BY_POS.get(key) == gameTime) {
            return false;
        }
        if (LAST_TICK_BY_POS.size() > 128) {
            LAST_TICK_BY_POS.clear();
        }
        LAST_TICK_BY_POS.put(key, gameTime);
        var cam = mc.gameRenderer.getMainCamera().getPosition();
        double dx = (pos.getX() + 0.5) - cam.x;
        double dy = (pos.getY() + 1.0) - cam.y;
        double dz = (pos.getZ() + 0.5) - cam.z;
        return dx * dx + dy * dy + dz * dz <= MAX_EFFECT_DIST_SQ;
    }

    public static void spawnLocalParticle(
            @NotNull Level level,
            @NotNull BlockPos origin,
            @NotNull Direction facing,
            @NotNull ParticleOptions particle,
            double lx,
            double ly,
            double lz,
            double vx,
            double vy,
            double vz
    ) {
        double dx = lx - 0.5;
        double dz = lz - 0.5;
        double rx;
        double rz;
        switch (facing) {
            case SOUTH -> {
                rx = -dx;
                rz = -dz;
            }
            case EAST -> {
                rx = -dz;
                rz = dx;
            }
            case WEST -> {
                rx = dz;
                rz = -dx;
            }
            default -> {
                rx = dx;
                rz = dz;
            }
        }
        level.addParticle(particle, origin.getX() + 0.5 + rx, origin.getY() + ly, origin.getZ() + 0.5 + rz, vx, vy, vz);
    }

    private static void playSubtleLocalSound(
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull SoundEvent sound,
            float volume,
            float pitch
    ) {
        level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, volume, pitch, false);
    }

    /** Industrial Arc Furnace: electric arc sparks, molten embers, hood heat shimmer &amp; subtle arc crackle. */
    public static void tickArcFurnace(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 3L == 0L) {
            double ex = 0.25 + rng.nextDouble() * 0.50;
            double ez = 0.44 + rng.nextDouble() * 0.22;
            spawnLocalParticle(level, pos, facing, ParticleTypes.ELECTRIC_SPARK, ex, 0.72, ez,
                    (rng.nextDouble() - 0.5) * 0.08, 0.05 + rng.nextDouble() * 0.06, (rng.nextDouble() - 0.5) * 0.08);
            if (rng.nextFloat() < 0.45F) {
                spawnLocalParticle(level, pos, facing, ParticleTypes.FLAME, 0.50 + (rng.nextDouble() - 0.5) * 0.36, 0.66, 0.56,
                        0.0, 0.025, 0.0);
            }
        }
        if (staggered % 7L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMOKE, 0.50 + (rng.nextDouble() - 0.5) * 0.25, 1.78, 0.68,
                    0.0, 0.035, 0.0);
        }
        if (staggered % 30L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 0.18F, 0.80F + rng.nextFloat() * 0.16F);
        }
        if (staggered == 15L || staggered == 75L) {
            playSubtleLocalSound(level, pos, SoundEvents.BEACON_AMBIENT, 0.13F, 1.45F);
        }
    }

    /** Vacuum Metallurgic Infuser (2x3x2, master 0,1,0): RF plasma sparks inside quartz bell, turbo-pump mist &amp; soft induction hum. */
    public static void tickVacuumInfuser(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 3L == 0L) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double rad = 0.16 + rng.nextDouble() * 0.16;
            spawnLocalParticle(level, pos, facing, ParticleTypes.ELECTRIC_SPARK,
                    1.00 + Math.cos(ang) * rad, 0.52 + rng.nextDouble() * 0.55, 1.00 + Math.sin(ang) * rad,
                    (rng.nextDouble() - 0.5) * 0.03, 0.02, (rng.nextDouble() - 0.5) * 0.03);
        }
        if (staggered % 6L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.END_ROD,
                    1.00 + (rng.nextDouble() - 0.5) * 0.24, 0.72, 1.00 + (rng.nextDouble() - 0.5) * 0.24,
                    0.0, 0.018, 0.0);
        }
        if (staggered % 12L == 0L) {
            // Subtle cool argon mist from twin top turbomolecular pumps (X=0.66 / 1.34, Y=1.98, Z=1.00)
            double px = (staggered % 24L == 0L) ? 0.66 : 1.34;
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD, px, 1.98, 1.00, 0.0, 0.02, 0.0);
        }
        if (staggered % 40L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BEACON_AMBIENT, 0.16F, 1.38F + rng.nextFloat() * 0.14F);
        }
    }

    /** Composite Autoclave (2x2x3, master 0,0,1): pressurized steam puffs from top relief valves &amp; rear vent stack. */
    public static void tickCompositeAutoclave(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 5L == 0L) {
            double valveX = (staggered % 10L == 0L) ? 0.72 : 1.28;
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD, valveX, 1.98, 0.57,
                    (rng.nextDouble() - 0.5) * 0.012, 0.045 + rng.nextDouble() * 0.02, (rng.nextDouble() - 0.5) * 0.012);
        }
        if (staggered % 9L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMOKE, 1.44, 2.00, 1.69,
                    0.0, 0.032, 0.0);
        }
        if (staggered % 36L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.FURNACE_FIRE_CRACKLE, 0.17F, 1.25F + rng.nextFloat() * 0.18F);
        }
    }

    /** Chemical Leaching Plant (3x3x2, master 1,1,0): agitated chemical vapor / bubbles inside cylindrical vat. */
    public static void tickChemicalLeaching(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime, boolean sulfuric) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 3L == 0L) {
            double bx = 0.52 + rng.nextDouble() * 0.90;
            double bz = 0.55 + rng.nextDouble() * 0.90;
            ParticleOptions p = sulfuric ? ParticleTypes.SNEEZE : ParticleTypes.SPLASH;
            spawnLocalParticle(level, pos, facing, p, bx, 0.96 + rng.nextDouble() * 0.24, bz,
                    (rng.nextDouble() - 0.5) * 0.015, 0.024, (rng.nextDouble() - 0.5) * 0.015);
        }
        if (staggered % 5L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.BUBBLE_POP,
                    0.58 + rng.nextDouble() * 0.78, 0.92, 0.62 + rng.nextDouble() * 0.76,
                    0.0, 0.02, 0.0);
        }
        if (staggered % 30L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.18F, 0.92F + rng.nextFloat() * 0.20F);
        }
    }

    /** Regolith Thermal Desorber (4x2x2, master 1,0,0): firebox flames, kiln plume, stitched cryo-condenser frost &amp; thermal roar. */
    public static void tickThermalDesorber(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 3L == 0L) {
            // Firebox embers behind front 3D steel grate bars
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMALL_FLAME,
                    0.26 + rng.nextDouble() * 1.04, 0.36 + rng.nextDouble() * 0.24, 0.18,
                    0.0, 0.015, -0.008);
        }
        if (staggered % 6L == 0L) {
            // Kiln thermal plume above drum
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMOKE,
                    0.20 + rng.nextDouble() * 1.30, 1.88, 1.00,
                    0.0, 0.028, 0.0);
        }
        if (staggered % 8L == 0L) {
            // Cryogenic condenser frost vapor atop stitched 4th-column towers (X=2.475)
            double tz = (staggered % 16L == 0L) ? 0.53 : 1.44;
            spawnLocalParticle(level, pos, facing, ParticleTypes.SNOWFLAKE,
                    2.475 + (rng.nextDouble() - 0.5) * 0.16, 1.98, tz,
                    0.0, 0.014, 0.0);
        }
        if (staggered % 32L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 0.18F, 0.86F + rng.nextFloat() * 0.16F);
        }
    }

    /** Subtle one-shot depressurization steam puff around the Autoclave front hatch seal when opened. */
    public static void emitAutoclaveHatchVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 6; i++) {
            double ang = (i / 6.0) * Math.PI * 2.0;
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    1.00 + Math.cos(ang) * 0.42, 1.09 + Math.sin(ang) * 0.42, -0.88,
                    (rng.nextDouble() - 0.5) * 0.025, 0.015 + rng.nextDouble() * 0.015, (rng.nextDouble() - 0.5) * 0.025);
        }
    }

    /** Subtle one-shot argon equalize mist puff around the VIM vacuum interlock collar when opened. */
    public static void emitVimInterlockVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 5; i++) {
            double ang = (i / 5.0) * Math.PI * 2.0;
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    1.00 + Math.cos(ang) * 0.58, 1.32, 1.00 + Math.sin(ang) * 0.58,
                    (rng.nextDouble() - 0.5) * 0.02, 0.012 + rng.nextDouble() * 0.012, (rng.nextDouble() - 0.5) * 0.02);
        }
    }

    /** Subtle one-shot vapor whiff from the Leaching Plant sampling hatch when opened with reagent inside. */
    public static void emitLeachingSamplingVapor(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, boolean sulfuric) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        ParticleOptions p = sulfuric ? ParticleTypes.SNEEZE : ParticleTypes.CLOUD;
        for (int i = 0; i < 4; i++) {
            spawnLocalParticle(level, pos, facing, p,
                    0.97 + (rng.nextDouble() - 0.5) * 0.24, 1.50, 0.55 + (rng.nextDouble() - 0.5) * 0.16,
                    (rng.nextDouble() - 0.5) * 0.012, 0.025 + rng.nextDouble() * 0.015, (rng.nextDouble() - 0.5) * 0.012);
        }
    }

    /** Subtle one-shot regolith dust puff from the Desorber feed hopper when its lid opens. */
    public static void emitDesorberHopperDust(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 4; i++) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMOKE,
                    -0.49 + (rng.nextDouble() - 0.5) * 0.30, 1.96, 0.56 + (rng.nextDouble() - 0.5) * 0.24,
                    (rng.nextDouble() - 0.5) * 0.012, 0.022 + rng.nextDouble() * 0.012, (rng.nextDouble() - 0.5) * 0.012);
        }
    }

    /** Industrial Rolling Press: metallic forming sparks &amp; rhythmic hydraulic ram compression sound. */
    public static void tickRollingPress(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 4L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.ELECTRIC_SPARK,
                    0.52 + (rng.nextDouble() - 0.5) * 0.24, 0.44, 0.50 + (rng.nextDouble() - 0.5) * 0.20,
                    (rng.nextDouble() - 0.5) * 0.07, 0.04 + rng.nextDouble() * 0.04, (rng.nextDouble() - 0.5) * 0.07);
        }
        if (staggered % 24L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.PISTON_CONTRACT, 0.16F, 0.72F + rng.nextFloat() * 0.10F);
        }
    }

    /** Fractional Distillation Refinery (2x3x2, master 0,1,0): firebox embers, top vapor plume &amp; gentle boiling crackle. */
    public static void tickRefinery(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 4L == 0L) {
            // Reboiler firebox embers behind front-left 3D steel grate
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMALL_FLAME,
                    0.46 + rng.nextDouble() * 0.30, -0.56 + rng.nextDouble() * 0.20, 0.14,
                    0.0, 0.012, -0.006);
        }
        if (staggered % 6L == 0L) {
            // Overhead relief valve & reflux vapor plume atop distillation tower
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    1.32 + (rng.nextDouble() - 0.5) * 0.22, 1.98, 1.02 + (rng.nextDouble() - 0.5) * 0.22,
                    (rng.nextDouble() - 0.5) * 0.01, 0.032 + rng.nextDouble() * 0.015, (rng.nextDouble() - 0.5) * 0.01);
        }
        if (staggered % 32L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.FURNACE_FIRE_CRACKLE, 0.16F, 0.90F + rng.nextFloat() * 0.16F);
        }
    }

    /** Subtle one-shot vapor/sulfur whiff from the Refinery front-right byproduct hopper when its inspection cover opens. */
    public static void emitRefinerySamplingVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 5; i++) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    1.47 + (rng.nextDouble() - 0.5) * 0.32, -0.34, 0.18 + (rng.nextDouble() - 0.5) * 0.10,
                    (rng.nextDouble() - 0.5) * 0.016, 0.018 + rng.nextDouble() * 0.014, -0.012);
        }
    }

    /** PEM Electrolytic Separator (2x1x1, FOOT left): electrolysis bubble pops, bipolar busbar micro-sparks &amp; soft DC hum. */
    public static void tickElectrolyticSeparator(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 4L == 0L) {
            double vx = (staggered % 8L == 0L) ? 0.48 : 1.36;
            spawnLocalParticle(level, pos, facing, ParticleTypes.BUBBLE_POP,
                    vx + (rng.nextDouble() - 0.5) * 0.18, 0.96, 0.50 + (rng.nextDouble() - 0.5) * 0.18,
                    0.0, 0.022, 0.0);
        }
        if (staggered % 10L == 0L) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.ELECTRIC_SPARK,
                    0.94 + (rng.nextDouble() - 0.5) * 0.14, 0.94, 0.50 + (rng.nextDouble() - 0.5) * 0.10,
                    (rng.nextDouble() - 0.5) * 0.03, 0.02, (rng.nextDouble() - 0.5) * 0.03);
        }
        if (staggered % 36L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BEACON_AMBIENT, 0.12F, 1.55F + rng.nextFloat() * 0.12F);
        }
    }

    /** Subtle one-shot mist whiff around the Electrolytic Separator safety visor when opened. */
    public static void emitElectrolyzerVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 5; i++) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    0.92 + (rng.nextDouble() - 0.5) * 0.58, 0.68, 0.14,
                    (rng.nextDouble() - 0.5) * 0.015, 0.016 + rng.nextDouble() * 0.012, -0.012);
        }
    }

    /** Cryogenic Gas Plant (3x2x2, master 1,0,0): turboexpander frost wisps, cold-box snowflakes &amp; crisp turbine hum. */
    public static void tickCryogenicGasPlant(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 4L == 0L) {
            // Cold frost wisps drifting across central finned cold-box coils (X=0.45..1.05, Y=1.05..1.65, Z=0.45)
            spawnLocalParticle(level, pos, facing, ParticleTypes.SNOWFLAKE,
                    0.46 + rng.nextDouble() * 0.58, 1.05 + rng.nextDouble() * 0.52, 0.36,
                    (rng.nextDouble() - 0.5) * 0.012, -0.008, -0.010);
        }
        if (staggered % 8L == 0L) {
            // Turboexpander intake swirl outside EAST (+X) cowling mouth (X=1.96, Y=1.35, Z=1.31)
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    1.96, 1.25 + rng.nextDouble() * 0.24, 1.15 + rng.nextDouble() * 0.32,
                    -0.025, 0.008, (rng.nextDouble() - 0.5) * 0.012);
        }
        if (staggered % 36L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.BEACON_AMBIENT, 0.13F, 1.65F + rng.nextFloat() * 0.14F);
        }
    }

    /** Subtle one-shot cold frost vapor puff from the Cryogenic Gas Plant cold-box hatch when opened. */
    public static void emitCryoHatchVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 6; i++) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.SNOWFLAKE,
                    0.75 + (rng.nextDouble() - 0.5) * 0.52, 1.25 + (rng.nextDouble() - 0.5) * 0.36, 0.22,
                    (rng.nextDouble() - 0.5) * 0.018, -0.012, -0.018);
        }
    }

    /** Sabatier Chemical Reactor (3x2x2, master 1,0,0): exothermic catalytic sparks, relief steam &amp; warm reactor hum. */
    public static void tickSabatierReactor(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing, long gameTime) {
        if (!shouldEmit(level, pos, gameTime)) {
            return;
        }
        long staggered = Math.floorMod(gameTime + pos.asLong(), 120L);
        RandomSource rng = level.random;
        if (staggered % 5L == 0L) {
            // Exothermic steam wisps from top SRV dome (X=0.50, Y=1.98, Z=0.92)
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    0.50 + (rng.nextDouble() - 0.5) * 0.16, 1.98, 0.92 + (rng.nextDouble() - 0.5) * 0.16,
                    (rng.nextDouble() - 0.5) * 0.010, 0.028 + rng.nextDouble() * 0.012, (rng.nextDouble() - 0.5) * 0.010);
        }
        if (staggered % 7L == 0L) {
            // Warm exhaust plume from WEST (-X) radiator fan mouth (X=-0.95, Y=1.28, Z=1.38)
            spawnLocalParticle(level, pos, facing, ParticleTypes.SMOKE,
                    -0.96, 1.20 + rng.nextDouble() * 0.16, 1.28 + rng.nextDouble() * 0.20,
                    -0.024, 0.010, (rng.nextDouble() - 0.5) * 0.010);
        }
        if (staggered % 34L == 0L) {
            playSubtleLocalSound(level, pos, SoundEvents.FURNACE_FIRE_CRACKLE, 0.16F, 1.08F + rng.nextFloat() * 0.14F);
        }
    }

    /** Subtle one-shot warm steam puff around the Sabatier Reactor viewport hatch when opened. */
    public static void emitSabatierHatchVent(@NotNull Level level, @NotNull BlockPos pos, @NotNull Direction facing) {
        if (!level.isClientSide) return;
        RandomSource rng = level.random;
        for (int i = 0; i < 6; i++) {
            spawnLocalParticle(level, pos, facing, ParticleTypes.CLOUD,
                    0.50 + (rng.nextDouble() - 0.5) * 0.44, 1.30 + (rng.nextDouble() - 0.5) * 0.34, 0.46,
                    (rng.nextDouble() - 0.5) * 0.016, 0.018 + rng.nextDouble() * 0.012, -0.016);
        }
    }
}
