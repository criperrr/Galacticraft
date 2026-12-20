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

package dev.galacticraft.mod.client.particle;

import dev.galacticraft.mod.client.disaster.ClientDisasterAtmosphere;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Custom translucent planetary disaster weather particle supporting wind-driven Martian dust motes,
 * diamond-dust cryogenic crystals, slanted Venusian acid streaks, ionized CME sparks, and indoor
 * quake ceiling dust — with smooth fade-in/fade-out and zero static allocation.
 */
@Environment(EnvType.CLIENT)
public class DisasterWeatherParticle extends TextureSheetParticle {
    public enum Kind {
        DUST_MOTE,
        CRYO_CRYSTAL,
        ACID_STREAK,
        PLASMA_SPARK,
        CEILING_DUST
    }

    private final Kind kind;
    private final float baseAlpha;
    private final float windCoupling;
    private final boolean emissive;

    protected DisasterWeatherParticle(
            ClientLevel level,
            double x, double y, double z,
            double vx, double vy, double vz,
            SpriteSet sprites,
            Kind kind
    ) {
        super(level, x, y, z, vx, vy, vz);
        this.kind = kind;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.hasPhysics = true;
        this.pickSprite(sprites);

        switch (kind) {
            case DUST_MOTE -> {
                this.rCol = 0.82F + this.random.nextFloat() * 0.14F;
                this.gCol = 0.46F + this.random.nextFloat() * 0.12F;
                this.bCol = 0.24F + this.random.nextFloat() * 0.08F;
                this.quadSize = 0.32F + this.random.nextFloat() * 0.42F;
                this.lifetime = 26 + this.random.nextInt(26);
                this.gravity = 0.015F;
                this.baseAlpha = 0.44F + this.random.nextFloat() * 0.22F;
                this.windCoupling = 0.16F;
                this.emissive = false;
            }
            case CRYO_CRYSTAL -> {
                this.rCol = 0.84F + this.random.nextFloat() * 0.16F;
                this.gCol = 0.94F + this.random.nextFloat() * 0.06F;
                this.bCol = 1.00F;
                this.quadSize = 0.10F + this.random.nextFloat() * 0.12F;
                this.lifetime = 28 + this.random.nextInt(28);
                this.gravity = 0.035F;
                this.baseAlpha = 0.65F + this.random.nextFloat() * 0.25F;
                this.windCoupling = 0.14F;
                this.emissive = true;
            }
            case ACID_STREAK -> {
                this.rCol = 0.68F + this.random.nextFloat() * 0.14F;
                this.gCol = 0.90F + this.random.nextFloat() * 0.10F;
                this.bCol = 0.24F + this.random.nextFloat() * 0.10F;
                this.quadSize = 0.18F + this.random.nextFloat() * 0.12F;
                this.lifetime = 14 + this.random.nextInt(12);
                this.gravity = 0.22F;
                this.baseAlpha = 0.70F;
                this.windCoupling = 0.08F;
                this.emissive = false;
            }
            case PLASMA_SPARK -> {
                boolean magenta = this.random.nextBoolean();
                this.rCol = magenta ? 0.95F : 0.32F;
                this.gCol = magenta ? 0.35F : 0.88F;
                this.bCol = 1.00F;
                this.quadSize = 0.11F + this.random.nextFloat() * 0.11F;
                this.lifetime = 12 + this.random.nextInt(14);
                this.gravity = -0.015F;
                this.baseAlpha = 0.85F;
                this.windCoupling = 0.05F;
                this.emissive = true;
            }
            case CEILING_DUST -> {
                float shade = 0.56F + this.random.nextFloat() * 0.22F;
                this.rCol = shade;
                this.gCol = shade * 0.95F;
                this.bCol = shade * 0.88F;
                this.quadSize = 0.09F + this.random.nextFloat() * 0.11F;
                this.lifetime = 24 + this.random.nextInt(22);
                this.gravity = 0.18F;
                this.baseAlpha = 0.72F;
                this.windCoupling = 0.0F;
                this.emissive = false;
            }
            default -> {
                this.baseAlpha = 0.6F;
                this.windCoupling = 0.0F;
                this.emissive = false;
            }
        }
        this.alpha = 0.0F;
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getLightColor(float partialTick) {
        return this.emissive ? 0xF000F0 : super.getLightColor(partialTick);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        // Smooth fade-in and fade-out envelope (never pops abruptly)
        float frac = (float) this.age / (float) Math.max(1, this.lifetime);
        float fadeIn = Mth.clamp(frac * 5.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp((1.0F - frac) * 3.5F, 0.0F, 1.0F);
        this.alpha = this.baseAlpha * fadeIn * fadeOut;

        if (this.windCoupling > 0.0F) {
            double targetWx = ClientDisasterAtmosphere.getWindVelX() * 0.42D;
            double targetWz = ClientDisasterAtmosphere.getWindVelZ() * 0.42D;
            this.xd = Mth.lerp(this.windCoupling, this.xd, targetWx);
            this.zd = Mth.lerp(this.windCoupling, this.zd, targetWz);
        }

        this.yd -= this.gravity * 0.16D;
        this.move(this.xd, this.yd, this.zd);

        if (this.onGround && (this.kind == Kind.ACID_STREAK || this.kind == Kind.CEILING_DUST)) {
            this.remove();
        }
    }

    public static @NotNull ParticleProvider<SimpleParticleType> provider(@NotNull SpriteSet sprites, @NotNull Kind kind) {
        return (type, level, x, y, z, vx, vy, vz) -> new DisasterWeatherParticle(level, x, y, z, vx, vy, vz, sprites, kind);
    }
}
