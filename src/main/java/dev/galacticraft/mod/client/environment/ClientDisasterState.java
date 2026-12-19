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

package dev.galacticraft.mod.client.environment;

import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.mod.disaster.GCDisasters;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side cache and atmospheric particle/camera-tremor/ambience driver for planetary disasters.
 */
@Environment(EnvType.CLIENT)
public final class ClientDisasterState {
    private static @Nullable DisasterSyncPayload latest;
    private static long receivedTick = 0L;

    private ClientDisasterState() {
    }

    public static void onSync(@NotNull DisasterSyncPayload payload) {
        latest = payload.hasDisaster() ? payload : null;
        Minecraft mc = Minecraft.getInstance();
        receivedTick = mc.level != null ? mc.level.getGameTime() : 0L;
    }

    public static void reset() {
        latest = null;
        receivedTick = 0L;
    }

    public static @Nullable DisasterSyncPayload getLatest() {
        return latest;
    }

    public static void clientTick(@NotNull Minecraft mc) {
        DisasterSyncPayload data = latest;
        if (data == null || !data.hasDisaster()) {
            return;
        }
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null || mc.isPaused()) {
            return;
        }
        DisasterPhase phase = DisasterPhase.byId(data.phaseOrdinal());
        if (phase != DisasterPhase.ACTIVE) {
            return;
        }

        // Gentle damped camera tremor during tectonic quakes and cryogeyser rifts
        if (data.shakeIntensity() > 0.05F && !player.isSpectator() && level.getGameTime() % 2L == 0L) {
            float t = (level.getGameTime() % 200L) * 0.9F;
            float amp = Math.min(0.65F, data.shakeIntensity() * 0.42F);
            player.setXRot(Mth.clamp(player.getXRot() + Mth.sin(t * 2.3F) * amp, -90.0F, 90.0F));
            player.setYRot(player.getYRot() + Mth.cos(t * 1.9F) * amp * 0.85F);
            if (level.getGameTime() % 35L == 0L) {
                level.playLocalSound(
                        player.getX(), player.getY(), player.getZ(),
                        SoundEvents.WARDEN_HEARTBEAT,
                        SoundSource.WEATHER,
                        0.45F, 0.55F, false
                );
            }
        }

        // Atmospheric particles around player for skyEffect
        ResourceLocation sky = data.skyEffectId();
        RandomSource rng = level.random;
        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        if (sky.equals(GCDisasters.SKY_DUST_STORM)) {
            for (int i = 0; i < 6; i++) {
                level.addParticle(
                        ParticleTypes.ASH,
                        px + (rng.nextDouble() - 0.5D) * 20.0D,
                        py + rng.nextDouble() * 8.0D,
                        pz + (rng.nextDouble() - 0.5D) * 20.0D,
                        -0.28D, -0.02D, 0.14D
                );
            }
        } else if (sky.equals(GCDisasters.SKY_CRYO_WAVE)) {
            for (int i = 0; i < 6; i++) {
                level.addParticle(
                        ParticleTypes.SNOWFLAKE,
                        px + (rng.nextDouble() - 0.5D) * 18.0D,
                        py + 1.0D + rng.nextDouble() * 8.0D,
                        pz + (rng.nextDouble() - 0.5D) * 18.0D,
                        -0.06D, -0.08D, 0.04D
                );
            }
        } else if (sky.equals(GCDisasters.SKY_VOLCANIC_ASH)) {
            for (int i = 0; i < 5; i++) {
                level.addParticle(
                        i == 0 ? ParticleTypes.LAVA : ParticleTypes.ASH,
                        px + (rng.nextDouble() - 0.5D) * 20.0D,
                        py + 2.0D + rng.nextDouble() * 8.0D,
                        pz + (rng.nextDouble() - 0.5D) * 20.0D,
                        0.0D, -0.05D, 0.0D
                );
            }
        } else if (sky.equals(GCDisasters.SKY_ACID_STORM)) {
            for (int i = 0; i < 4; i++) {
                level.addParticle(
                        ParticleTypes.SPORE_BLOSSOM_AIR,
                        px + (rng.nextDouble() - 0.5D) * 16.0D,
                        py + 1.5D + rng.nextDouble() * 7.0D,
                        pz + (rng.nextDouble() - 0.5D) * 16.0D,
                        0.0D, -0.14D, 0.0D
                );
            }
        } else if (sky.equals(GCDisasters.SKY_SOLAR_CME) || sky.equals(GCDisasters.SKY_RADIATION_SURGE) || sky.equals(GCDisasters.SKY_EM_BLACKOUT)) {
            if (level.getGameTime() % 3L == 0L) {
                level.addParticle(
                        ParticleTypes.ELECTRIC_SPARK,
                        px + (rng.nextDouble() - 0.5D) * 16.0D,
                        py + 1.0D + rng.nextDouble() * 6.0D,
                        pz + (rng.nextDouble() - 0.5D) * 16.0D,
                        0.0D, 0.04D, 0.0D
                );
            }
        }
    }
}
