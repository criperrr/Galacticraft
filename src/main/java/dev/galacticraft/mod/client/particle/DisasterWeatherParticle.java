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
 * Animated translucent planetary disaster weather particle supporting organic multi-variant
 * Martian dust plumes, tumbling diamond-dust cryogenic needles, slanted Venusian acid streaks,
 * flickering ionized CME sparks, and falling quake ceiling debris.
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
    private final float baseQuadSize;
    private final float windCoupling;
    private final float rollSpeed;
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

        float catScale = Mth.clamp(ClientDisasterAtmosphere.getSmoothedIntensityScale(), 0.55F, 1.65F);
        float sizeBoost = 0.80F + 0.28F * catScale; // CAT I ~0.95x -> CAT IV ~1.26x

        switch (kind) {
            case DUST_MOTE -> {
                this.rCol = 0.82F + this.random.nextFloat() * 0.14F;
                this.gCol = 0.44F + this.random.nextFloat() * 0.12F;
                this.bCol = 0.20F + this.random.nextFloat() * 0.08F;
                // Keep billboards crisp & volumetric (0.38..0.82) so close motes never cover half the screen
                this.baseQuadSize = Mth.clamp((0.38F + this.random.nextFloat() * 0.36F) * sizeBoost, 0.34F, 0.84F);
                this.quadSize = this.baseQuadSize;
                this.lifetime = 26 + this.random.nextInt(18);
                this.gravity = 0.010F;
                this.baseAlpha = Mth.clamp((0.46F + this.random.nextFloat() * 0.24F) * (0.82F + 0.20F * catScale), 0.35F, 0.82F);
                this.windCoupling = 0.22F;
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                this.rollSpeed = (this.random.nextFloat() - 0.5F) * 0.14F;
                this.emissive = false;
            }
            case CRYO_CRYSTAL -> {
                this.rCol = 0.88F + this.random.nextFloat() * 0.12F;
                this.gCol = 0.95F + this.random.nextFloat() * 0.05F;
                this.bCol = 1.00F;
                // Crisp, clearly visible diamond-dust & ice-needle squall crystals (naturally lit at night!)
                this.baseQuadSize = (0.105F + this.random.nextFloat() * 0.095F) * sizeBoost;
                this.quadSize = this.baseQuadSize;
                this.lifetime = 30 + this.random.nextInt(24);
                this.gravity = 0.032F;
                this.baseAlpha = Mth.clamp((0.72F + this.random.nextFloat() * 0.24F) * (0.86F + 0.16F * catScale), 0.60F, 0.96F);
                this.windCoupling = 0.20F;
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                this.rollSpeed = (this.random.nextFloat() - 0.5F) * 0.30F;
                this.emissive = false;
            }
            case ACID_STREAK -> {
                this.rCol = 0.72F + this.random.nextFloat() * 0.14F;
                this.gCol = 0.94F + this.random.nextFloat() * 0.06F;
                this.bCol = 0.20F + this.random.nextFloat() * 0.10F;
                this.baseQuadSize = (0.20F + this.random.nextFloat() * 0.14F) * sizeBoost;
                this.quadSize = this.baseQuadSize;
                this.lifetime = 14 + this.random.nextInt(12);
                this.gravity = 0.28F;
                this.baseAlpha = 0.84F;
                this.windCoupling = 0.12F;
                this.roll = 0.0F;
                this.oRoll = 0.0F;
                this.rollSpeed = 0.0F;
                this.emissive = true;
            }
            case PLASMA_SPARK -> {
                boolean magenta = this.random.nextBoolean();
                this.rCol = magenta ? 0.96F : 0.34F;
                this.gCol = magenta ? 0.38F : 0.90F;
                this.bCol = 1.00F;
                this.baseQuadSize = 0.07F + this.random.nextFloat() * 0.08F;
                this.quadSize = this.baseQuadSize;
                this.lifetime = 10 + this.random.nextInt(12);
                this.gravity = -0.018F;
                this.baseAlpha = 0.88F;
                this.windCoupling = 0.06F;
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                this.rollSpeed = (this.random.nextFloat() - 0.5F) * 0.35F;
                this.emissive = true;
            }
            case CEILING_DUST -> {
                float shade = 0.56F + this.random.nextFloat() * 0.24F;
                this.rCol = shade;
                this.gCol = shade * 0.95F;
                this.bCol = shade * 0.88F;
                this.baseQuadSize = 0.075F + this.random.nextFloat() * 0.085F;
                this.quadSize = this.baseQuadSize;
                this.lifetime = 22 + this.random.nextInt(20);
                this.gravity = 0.20F;
                this.baseAlpha = 0.74F;
                this.windCoupling = 0.0F;
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                this.rollSpeed = (this.random.nextFloat() - 0.5F) * 0.28F;
                this.emissive = false;
            }
            default -> {
                this.baseQuadSize = 0.15F;
                this.baseAlpha = 0.6F;
                this.windCoupling = 0.0F;
                this.rollSpeed = 0.0F;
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
        if (this.emissive) {
            return 0xF000F0;
        }
        int light = super.getLightColor(partialTick);
        if (this.kind == Kind.CRYO_CRYSTAL) {
            // Subtle moonlight specular floor (never neon fullbright at pitch-dark midnight)
            int block = Math.max(4, (light >> 4) & 0xF);
            int sky = Math.max(6, (light >> 20) & 0xF);
            return (sky << 20) | (block << 4);
        }
        return light;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        // Smooth fade-in and fade-out envelope with subtle per-kind animation
        float frac = (float) this.age / (float) Math.max(1, this.lifetime);
        float fadeIn = Mth.clamp(frac * 5.0F, 0.0F, 1.0F);
        float fadeOut = Mth.clamp((1.0F - frac) * 3.2F, 0.0F, 1.0F);
        float animAlpha = this.baseAlpha * fadeIn * fadeOut;

        if (this.kind == Kind.DUST_MOTE) {
            // Dust wisps softly expand and shear as they drift in the wind
            this.quadSize = this.baseQuadSize * (0.85F + 0.55F * frac);
        } else if (this.kind == Kind.PLASMA_SPARK) {
            // Electric ionized flicker
            animAlpha *= (0.62F + 0.38F * Mth.sin(this.age * 1.9F + this.roll));
        } else if (this.kind == Kind.CRYO_CRYSTAL) {
            // Subtle diamond-dust specular glint as crystal tumbles
            animAlpha *= (0.74F + 0.26F * Mth.sin(this.age * 0.9F + this.roll));
        }
        this.alpha = Mth.clamp(animAlpha, 0.0F, 0.95F);
        this.roll += this.rollSpeed;

        if (this.windCoupling > 0.0F) {
            double targetWx = ClientDisasterAtmosphere.getWindVelX() * 0.46D;
            double targetWz = ClientDisasterAtmosphere.getWindVelZ() * 0.46D;
            this.xd = Mth.lerp(this.windCoupling, this.xd, targetWx);
            this.zd = Mth.lerp(this.windCoupling, this.zd, targetWz);
        }

        this.yd -= this.gravity * 0.16D;
        this.move(this.xd, this.yd, this.zd);

        if (this.onGround && (this.kind == Kind.ACID_STREAK || this.kind == Kind.CEILING_DUST || this.kind == Kind.CRYO_CRYSTAL)) {
            this.remove();
        }
    }

    public static @NotNull ParticleProvider<SimpleParticleType> provider(@NotNull SpriteSet sprites, @NotNull Kind kind) {
        return (type, level, x, y, z, vx, vy, vz) -> new DisasterWeatherParticle(level, x, y, z, vx, vy, vz, sprites, kind);
    }
}
