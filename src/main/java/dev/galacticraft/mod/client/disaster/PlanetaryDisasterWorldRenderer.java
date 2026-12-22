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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraft.api.disaster.DisasterPhase;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.model.GCRenderTypes;
import dev.galacticraft.mod.events.GCGasGiantAtmosphereHandler;
import dev.galacticraft.mod.network.s2c.DisasterEventVfxPayload;
import dev.galacticraft.mod.network.s2c.DisasterSyncPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Sodium 0.6 and Iris Shaders-compatible 3D planetary disaster world &amp; sky VFX renderer.
 * <p>
 * Submits all translucent and emissive geometry strictly via {@link MultiBufferSource} using
 * {@link RenderType#lightning()} and {@link GCRenderTypes#disasterTranslucent()}, performing
 * camera subtraction in {@code double} precision to prevent far-coordinate float32 jitter.
 */
@Environment(EnvType.CLIENT)
public final class PlanetaryDisasterWorldRenderer {
    private static final int MAX_VFX_EVENTS = 28;
    private static final int BOLIDE_POOL_SIZE = 56;
    private static final int WIND_RIBBON_POOL_SIZE = 72;

    // Precomputed smooth overcast sky dome lookup tables (12 rings for silky horizon-to-zenith gradient!)
    private static final int OVERCAST_RINGS = 12;
    private static final int OVERCAST_SEGS = 32;
    private static final float[] OVERCAST_RING_Y = new float[OVERCAST_RINGS + 1];
    private static final float[] OVERCAST_RING_R = new float[OVERCAST_RINGS + 1];
    private static final float[] OVERCAST_RING_FADE = new float[OVERCAST_RINGS + 1];
    private static final float[] OVERCAST_SEG_COS = new float[OVERCAST_SEGS + 1];
    private static final float[] OVERCAST_SEG_SIN = new float[OVERCAST_SEGS + 1];

    // Precomputed unit-hemisphere lookup tables for zero-allocation meteor fireball domes
    private static final int DOME_RINGS = 4;
    private static final int DOME_SEGS = 12;
    private static final float[] DOME_RING_Y = new float[DOME_RINGS + 1];
    private static final float[] DOME_RING_R = new float[DOME_RINGS + 1];
    private static final float[] DOME_SEG_COS = new float[DOME_SEGS + 1];
    private static final float[] DOME_SEG_SIN = new float[DOME_SEGS + 1];

    static {
        // Full overcast sky sphere from -0.35 rad (deep below horizon to completely seal chunk silhouettes) to +pi/2 zenith
        for (int r = 0; r <= OVERCAST_RINGS; r++) {
            float frac = (float) r / (float) OVERCAST_RINGS;
            double elev = -0.35D + frac * (Math.PI * 0.5D + 0.35D);
            OVERCAST_RING_Y[r] = (float) Math.sin(elev);
            OVERCAST_RING_R[r] = (float) Math.cos(elev);
            // Full uniform storm sky cover (zero clear-sky cutout above chunk horizon!)
            OVERCAST_RING_FADE[r] = 1.0F;
        }
        for (int s = 0; s <= OVERCAST_SEGS; s++) {
            double ang = (s * Math.PI * 2.0D) / OVERCAST_SEGS;
            OVERCAST_SEG_COS[s] = (float) Math.cos(ang);
            OVERCAST_SEG_SIN[s] = (float) Math.sin(ang);
        }
        for (int r = 0; r <= DOME_RINGS; r++) {
            double elev = (r * Math.PI * 0.5D) / DOME_RINGS;
            DOME_RING_Y[r] = (float) Math.sin(elev);
            DOME_RING_R[r] = (float) Math.cos(elev);
        }
        for (int s = 0; s <= DOME_SEGS; s++) {
            double ang = (s * Math.PI * 2.0D) / DOME_SEGS;
            DOME_SEG_COS[s] = (float) Math.cos(ang);
            DOME_SEG_SIN[s] = (float) Math.sin(ang);
        }
    }

    private static final class ActiveVfx {
        final byte kind;
        final double x1, y1, z1;
        final double x2, y2, z2;
        final float scale;
        int age;
        final int maxAge;
        final long seed;

        ActiveVfx(byte kind, double x1, double y1, double z1, double x2, double y2, double z2, float scale, int maxAge, long seed) {
            this.kind = kind;
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.x2 = x2;
            this.y2 = y2;
            this.z2 = z2;
            this.scale = scale;
            this.maxAge = maxAge;
            this.seed = seed;
        }
    }

    private static final class SkyBolide {
        boolean active;
        float azimuth;
        float startElev;
        float speedAz;
        float speedEl;
        int age;
        int maxAge;
        float brightness;
        byte spectralType;
    }

    private static final class WindRibbon {
        boolean active;
        double x, y, z;
        double vx, vz;
        float length;
        float halfH;
        int age;
        int maxAge;
        float alpha;
    }

    private static final List<ActiveVfx> ACTIVE_VFX = new ArrayList<>();
    private static final SkyBolide[] BOLIDES = new SkyBolide[BOLIDE_POOL_SIZE];
    private static final WindRibbon[] WIND_RIBBONS = new WindRibbon[WIND_RIBBON_POOL_SIZE];
    private static final Random SCRATCH_RNG = new Random();

    static {
        for (int i = 0; i < BOLIDE_POOL_SIZE; i++) {
            BOLIDES[i] = new SkyBolide();
        }
        for (int i = 0; i < WIND_RIBBON_POOL_SIZE; i++) {
            WIND_RIBBONS[i] = new WindRibbon();
        }
    }

    private PlanetaryDisasterWorldRenderer() {
    }

    public static void reset() {
        ACTIVE_VFX.clear();
        for (SkyBolide b : BOLIDES) {
            b.active = false;
        }
        for (WindRibbon w : WIND_RIBBONS) {
            w.active = false;
        }
    }

    public static void onEventVfx(@NotNull DisasterEventVfxPayload payload) {
        if (ACTIVE_VFX.size() >= MAX_VFX_EVENTS) {
            ACTIVE_VFX.remove(0);
        }
        int maxAge = switch (payload.eventKind()) {
            case DisasterEventVfxPayload.KIND_DEFLECTOR_BEAM -> 14;
            case DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE -> 22 + Math.round(Mth.clamp(payload.scale(), 1.0F, 7.0F) * 2.0F);
            case DisasterEventVfxPayload.KIND_DUST_LIGHTNING, DisasterEventVfxPayload.KIND_ACID_LIGHTNING -> 10;
            default -> 9;
        };
        long seed = Double.doubleToLongBits(payload.x1() * 31.0D + payload.z2() * 17.0D) ^ System.nanoTime();
        ACTIVE_VFX.add(new ActiveVfx(
                payload.eventKind(),
                payload.x1(), payload.y1(), payload.z1(),
                payload.x2(), payload.y2(), payload.z2(),
                payload.scale(),
                maxAge,
                seed
        ));
    }

    public static void clientTick(
            @NotNull ClientLevel level,
            @NotNull LocalPlayer player,
            @Nullable DisasterSyncPayload data,
            @NotNull DisasterVisualProfile profile,
            float intensity,
            float intensityScale
    ) {
        Iterator<ActiveVfx> it = ACTIVE_VFX.iterator();
        while (it.hasNext()) {
            ActiveVfx vfx = it.next();
            if (++vfx.age >= vfx.maxAge) {
                it.remove();
            }
        }

        float norm = Mth.clamp((intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        float activeOnset = (data != null && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE)
                ? Mth.clamp(ClientDisasterAtmosphere.getLocalElapsedActiveTicks() / 60.0F, 0.0F, 1.0F)
                : 0.0F;
        boolean spawnBolides = profile.hasSkyBolides()
                && intensity > 0.05F
                && data != null
                && DisasterPhase.byId(data.phaseOrdinal()) != DisasterPhase.NONE;
        int activeCap = Mth.clamp(Math.round(Mth.lerp(norm, 10.0F, (float) BOLIDE_POOL_SIZE)), 8, BOLIDE_POOL_SIZE);
        // Coherent celestial radiant direction locked to the storm's orbital entry azimuth
        float radiantAz = ClientDisasterAtmosphere.getWindAngleRad();
        for (int i = 0; i < BOLIDES.length; i++) {
            SkyBolide b = BOLIDES[i];
            if (b.active) {
                b.azimuth += b.speedAz;
                b.startElev -= b.speedEl;
                if (++b.age >= b.maxAge || b.startElev < 0.05F) {
                    b.active = false;
                }
            } else if (i < activeCap && spawnBolides && level.random.nextFloat() < (0.045F + 0.085F * norm) * intensity) {
                b.active = true;
                // Stream out from a coherent sky radiant sector with natural angular spread
                float spread = (level.random.nextFloat() - 0.5F) * 2.6F;
                b.azimuth = radiantAz + spread;
                b.startElev = 0.36F + level.random.nextFloat() * 0.96F;
                b.speedAz = Mth.clamp(spread * 0.016F + (level.random.nextFloat() - 0.5F) * 0.014F, -0.048F, 0.048F);
                b.speedEl = 0.020F + level.random.nextFloat() * 0.030F;
                b.age = 0;
                b.maxAge = 14 + level.random.nextInt(18);
                b.brightness = 0.65F + level.random.nextFloat() * 0.35F;
                // Spectral composition: 0=Mg emerald-white, 1=Na golden-amber, 2=Fe incandescent white-orange
                float specRoll = level.random.nextFloat();
                b.spectralType = specRoll < 0.20F ? (byte) 0 : (specRoll < 0.60F ? (byte) 1 : (byte) 2);
            }
        }

        // Update 3D atmospheric wind-shear / sulfuric-mist ribbons (smooth continuous ramp, zero category jumps!)
        boolean isAcid = profile.audioKind() == DisasterVisualProfile.AudioLoopKind.ACID_SIZZLE;
        boolean spawnRibbons = intensity > 0.08F
                && activeOnset > 0.02F
                && data != null
                && DisasterPhase.byId(data.phaseOrdinal()) == DisasterPhase.ACTIVE
                && (profile.audioKind() == DisasterVisualProfile.AudioLoopKind.DUST_WIND
                || profile.audioKind() == DisasterVisualProfile.AudioLoopKind.CRYO_WIND
                || isAcid)
                && ClientDisasterAtmosphere.getShelterFactor() < 0.72F;
        int ribbonCap = Mth.clamp(Math.round(Mth.lerp(norm, 8.0F, (float) WIND_RIBBON_POOL_SIZE) * (isAcid ? 0.55F : 1.0F)), 6, WIND_RIBBON_POOL_SIZE);
        double dirX = Math.cos(ClientDisasterAtmosphere.getWindAngleRad());
        double dirZ = Math.sin(ClientDisasterAtmosphere.getWindAngleRad());
        double speed = (isAcid ? (0.18D + 0.14D * norm) : (0.58D + 0.78D * norm)) * ClientDisasterAtmosphere.getGustFactor();
        for (int i = 0; i < WIND_RIBBONS.length; i++) {
            WindRibbon w = WIND_RIBBONS[i];
            if (w.active) {
                w.x += w.vx;
                w.z += w.vz;
                if (++w.age >= w.maxAge) {
                    w.active = false;
                }
            } else if (i < ribbonCap && spawnRibbons && level.random.nextFloat() < (0.20F + 0.42F * norm) * intensity * activeOnset) {
                boolean farCurtain = (i % 3 == 0);
                double spreadSide = farCurtain ? 50.0D : 24.0D;
                double side = (level.random.nextDouble() - 0.5D) * spreadSide;
                if (Math.abs(side) < 3.0D) {
                    side = side < 0.0D ? -3.4D : 3.4D;
                }
                double upwind = farCurtain
                        ? (18.0D + level.random.nextDouble() * 22.0D)
                        : (8.0D + level.random.nextDouble() * 14.0D);
                double sx = player.getX() - dirX * upwind - dirZ * side;
                double sz = player.getZ() - dirZ * upwind + dirX * side;
                int bx = Mth.floor(sx);
                int bz = Mth.floor(sz);
                if (!level.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                int surfY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bx, bz);
                double sy = isAcid
                        ? (surfY + 0.45D + level.random.nextDouble() * 2.4D)
                        : (farCurtain
                        ? (surfY + 0.7D + level.random.nextDouble() * 7.5D)
                        : Math.max(surfY + 0.35D, player.getY() + 0.1D + level.random.nextDouble() * 5.2D));
                w.active = true;
                w.x = sx;
                w.y = sy;
                w.z = sz;
                w.vx = dirX * speed * (farCurtain ? 1.15D : 1.0D);
                w.vz = dirZ * speed * (farCurtain ? 1.15D : 1.0D);
                w.length = (farCurtain ? 10.0F : 6.0F) + level.random.nextFloat() * 7.0F;
                w.halfH = (farCurtain ? 0.42F : 0.18F) + level.random.nextFloat() * (0.14F + 0.24F * norm);
                w.age = 0;
                w.maxAge = (isAcid ? 34 : 20) + level.random.nextInt(18);
                w.alpha = Mth.clamp((0.20F + level.random.nextFloat() * 0.22F) * (0.72F + 0.48F * norm), 0.16F, 0.58F);
            }
        }
    }

    /**
     * Hooked into {@code WorldRenderEvents.AFTER_ENTITIES} (where {@code context.matrixStack()} and
     * camera frustum transforms are active, opaque terrain and entities already wrote depth, and
     * translucent blocks and particles have NOT rendered yet) so the storm overcast sky dome seals
     * 100% of open sky &amp; stars while all snow/dust/acid particles render crisply in front of it.
     */
    public static void renderSkyOvercast(@NotNull WorldRenderContext context) {
        ClientLevel level = context.world();
        PoseStack poseStack = context.matrixStack();
        MultiBufferSource consumers = context.consumers();
        if (level == null || poseStack == null || consumers == null) {
            return;
        }
        float intensity = ClientDisasterAtmosphere.getSmoothedIntensity();
        DisasterVisualProfile profile = ClientDisasterAtmosphere.getProfile();
        if (intensity <= 0.01F || !profile.hasStormCanopy()) {
            return;
        }
        double camY = context.camera().getPosition().y;
        if (camY >= Constant.ATMOSPHERE_EXIT_END || GCGasGiantAtmosphereHandler.isGasGiant(level.dimension())) {
            return;
        }
        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
        float timeSec = ((Math.floorMod(level.getGameTime(), 72_000L)) + partialTick) * 0.05F;
        Matrix4f matrix = poseStack.last().pose();
        renderStormOvercastDome(consumers, matrix, camY, timeSec, intensity, ClientDisasterAtmosphere.getSmoothedIntensityScale());
    }

    public static void render(@NotNull WorldRenderContext context) {
        ClientLevel level = context.world();
        PoseStack poseStack = context.matrixStack();
        MultiBufferSource consumers = context.consumers();
        if (level == null || poseStack == null || consumers == null) {
            return;
        }

        float intensity = ClientDisasterAtmosphere.getSmoothedIntensity();
        float intensityScale = ClientDisasterAtmosphere.getSmoothedIntensityScale();
        DisasterVisualProfile profile = ClientDisasterAtmosphere.getProfile();
        boolean hasEvents = !ACTIVE_VFX.isEmpty();
        if (intensity <= 0.005F && !hasEvents) {
            return;
        }

        Vec3 camPos = context.camera().getPosition();
        double camX = camPos.x;
        double camY = camPos.y;
        double camZ = camPos.z;
        float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
        float timeSec = ((Math.floorMod(level.getGameTime(), 72_000L)) + partialTick) * 0.05F;
        Matrix4f matrix = poseStack.last().pose();

        // 1. 3D wind-shear & sulfuric mist ribbons (rendered after translucent terrain/particles)
        if (intensity > 0.01F
                && camY < Constant.ATMOSPHERE_EXIT_END
                && !GCGasGiantAtmosphereHandler.isGasGiant(level.dimension())
                && (profile.audioKind() == DisasterVisualProfile.AudioLoopKind.DUST_WIND
                || profile.audioKind() == DisasterVisualProfile.AudioLoopKind.CRYO_WIND
                || profile.audioKind() == DisasterVisualProfile.AudioLoopKind.ACID_SIZZLE)) {
            renderWindShearRibbons(consumers, matrix, camX, camY, camZ, partialTick, profile, intensity);
        }

        // 2. Additive emissive phenomena
        boolean anyAdditive = hasEvents
                || (intensity > 0.01F && (profile.hasCmeAurora() || profile.hasSkyBolides()));
        if (anyAdditive) {
            VertexConsumer addBuf = consumers.getBuffer(RenderType.lightning());
            if (intensity > 0.01F && profile.hasCmeAurora()) {
                renderCmeAuroraCurtains(addBuf, matrix, timeSec, intensity, intensityScale);
            }
            if (intensity > 0.01F && profile.hasSkyBolides()) {
                renderSkyBolides(addBuf, matrix, partialTick, intensity);
            }
            if (hasEvents) {
                for (ActiveVfx vfx : ACTIVE_VFX) {
                    if (vfx.kind == DisasterEventVfxPayload.KIND_DEFLECTOR_BEAM) {
                        renderDeflectorBeam(addBuf, matrix, vfx, camX, camY, camZ, partialTick);
                    } else if (vfx.kind == DisasterEventVfxPayload.KIND_METEOR_SHOCKWAVE) {
                        renderMeteorImpactVfx(addBuf, matrix, vfx, camX, camY, camZ, partialTick);
                    } else if (vfx.kind == DisasterEventVfxPayload.KIND_EM_ARC) {
                        renderJaggedBolt(addBuf, matrix, vfx, camX, camY, camZ, partialTick, 6, 0.06F, 0.38F, 0.62F, 0.88F, 1.0F);
                    } else if (vfx.kind == DisasterEventVfxPayload.KIND_DUST_LIGHTNING) {
                        renderJaggedBolt(addBuf, matrix, vfx, camX, camY, camZ, partialTick, 10, 0.24F, 1.9F, 1.0F, 0.68F, 0.42F);
                        renderJaggedBolt(addBuf, matrix, vfx, camX, camY, camZ, partialTick, 10, 0.09F, 1.9F, 1.0F, 0.94F, 0.88F);
                    } else if (vfx.kind == DisasterEventVfxPayload.KIND_ACID_LIGHTNING) {
                        renderJaggedBolt(addBuf, matrix, vfx, camX, camY, camZ, partialTick, 9, 0.28F, 2.4F, 0.72F, 1.0F, 0.35F);
                    }
                }
            }
            if (consumers instanceof MultiBufferSource.BufferSource bs) {
                bs.endBatch(RenderType.lightning());
            }
        }
    }

    /**
     * Full seamless storm sky envelope using the EXACT live {@code FogRendererMixin} fog RGB at up to
     * 98% opacity — completely erasing the clear-sky / chunk-loading horizon silhouette during storms.
     */
    private static void renderStormOvercastDome(
            @NotNull MultiBufferSource consumers,
            @NotNull Matrix4f matrix,
            double camY,
            float timeSec,
            float intensity,
            float intensityScale
    ) {
        float spaceFade = camY <= Constant.ATMOSPHERE_FADE_START
                ? 1.0F
                : 1.0F - Mth.clamp((float) ((camY - Constant.ATMOSPHERE_FADE_START) / (double) (Constant.ATMOSPHERE_EXIT_END - Constant.ATMOSPHERE_FADE_START)), 0.0F, 1.0F);
        if (spaceFade <= 0.01F) {
            return;
        }

        float flash = ClientDisasterAtmosphere.getFlashBrightness() * 0.35F;
        float fogR = Mth.clamp(ClientDisasterAtmosphere.getLastFogR() + flash, 0.0F, 1.0F);
        float fogG = Mth.clamp(ClientDisasterAtmosphere.getLastFogG() + flash, 0.0F, 1.0F);
        float fogB = Mth.clamp(ClientDisasterAtmosphere.getLastFogB() + flash * 1.1F, 0.0F, 1.0F);

        // Horizon-to-zenith overcast envelope scaling smoothly with CAT I..IV:
        // CAT I keeps a brooding hazy horizon (0.74) with partially veiled zenith (0.34),
        // while CAT III-IV seals 100% opaque horizon-to-zenith so no sun/stars bleed through!
        float norm = Mth.clamp((intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        float horizonOpacity = Mth.clamp(Mth.lerp((float) Math.pow(norm, 0.70D), 0.74F, 1.00F) * intensity * spaceFade, 0.0F, 1.0F);
        float zenithOpacity = Mth.clamp(Mth.lerp((float) Math.pow(norm, 0.85D), 0.34F, 1.00F) * intensity * spaceFade, 0.0F, 1.0F);
        if (horizonOpacity <= 0.008F) {
            return;
        }

        // Place overcast dome strictly BEHIND every loaded chunk corner (including 32ch diagonal 724m)
        // and safely inside getDepthFar() = renderChunks * 64.
        int renderChunks = Math.max(4, net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance());
        float domeRadius = Mth.clamp(renderChunks * 24.0F, 96.0F, renderChunks * 48.0F);
        float windPhase = timeSec * (0.65F + 0.45F * intensityScale);
        float windAng = ClientDisasterAtmosphere.getWindAngleRad();
        VertexConsumer buf = consumers.getBuffer(GCRenderTypes.disasterTranslucent());

        for (int ring = 0; ring < OVERCAST_RINGS; ring++) {
            float frac0 = (float) ring / (float) OVERCAST_RINGS;
            float frac1 = (float) (ring + 1) / (float) OVERCAST_RINGS;
            float y0 = OVERCAST_RING_Y[ring] * domeRadius;
            float y1 = OVERCAST_RING_Y[ring + 1] * domeRadius;
            float rad0 = OVERCAST_RING_R[ring] * domeRadius;
            float rad1 = OVERCAST_RING_R[ring + 1] * domeRadius;
            float alpha0 = Mth.lerp(frac0 * frac0, horizonOpacity, zenithOpacity);
            float alpha1 = Mth.lerp(frac1 * frac1, horizonOpacity, zenithOpacity);
            // Exact fog color at horizon (frac=0..0.2) churning into moody storm clouds overhead (up to 24% deeper)
            float shade0 = 1.0F - (0.18F + 0.06F * intensityScale) * frac0 * frac0;
            float shade1 = 1.0F - (0.18F + 0.06F * intensityScale) * frac1 * frac1;

            for (int seg = 0; seg < OVERCAST_SEGS; seg++) {
                float c0 = OVERCAST_SEG_COS[seg];
                float s0 = OVERCAST_SEG_SIN[seg];
                float c1 = OVERCAST_SEG_COS[seg + 1];
                float s1 = OVERCAST_SEG_SIN[seg + 1];

                float ang0 = (float) (seg * Math.PI * 2.0D / OVERCAST_SEGS) - windAng;
                float ang1 = (float) ((seg + 1) * Math.PI * 2.0D / OVERCAST_SEGS) - windAng;
                // Dual animated storm-cloud wave layers visibly churning across the sky canopy
                float wave0 = 0.065F * Mth.sin(ang0 * 3.0F + ring * 1.1F - windPhase)
                        + 0.040F * Mth.cos(ang0 * 5.0F - ring * 0.7F + windPhase * 1.35F);
                float wave1 = 0.065F * Mth.sin(ang1 * 3.0F + ring * 1.1F - windPhase)
                        + 0.040F * Mth.cos(ang1 * 5.0F - ring * 0.7F + windPhase * 1.35F);
                float wave0Hi = 0.065F * Mth.sin(ang0 * 3.0F + (ring + 1) * 1.1F - windPhase)
                        + 0.040F * Mth.cos(ang0 * 5.0F - (ring + 1) * 0.7F + windPhase * 1.35F);
                float wave1Hi = 0.065F * Mth.sin(ang1 * 3.0F + (ring + 1) * 1.1F - windPhase)
                        + 0.040F * Mth.cos(ang1 * 5.0F - (ring + 1) * 0.7F + windPhase * 1.35F);
                float ripple0 = 1.0F + frac0 * wave0;
                float ripple1 = 1.0F + frac0 * wave1;
                float ripple0Hi = 1.0F + frac1 * wave0Hi;
                float ripple1Hi = 1.0F + frac1 * wave1Hi;

                float r00 = Mth.clamp(fogR * shade0 * ripple0, 0.0F, 1.0F);
                float g00 = Mth.clamp(fogG * shade0 * ripple0, 0.0F, 1.0F);
                float b00 = Mth.clamp(fogB * shade0 * ripple0, 0.0F, 1.0F);
                float r10 = Mth.clamp(fogR * shade0 * ripple1, 0.0F, 1.0F);
                float g10 = Mth.clamp(fogG * shade0 * ripple1, 0.0F, 1.0F);
                float b10 = Mth.clamp(fogB * shade0 * ripple1, 0.0F, 1.0F);
                float r01 = Mth.clamp(fogR * shade1 * ripple0Hi, 0.0F, 1.0F);
                float g01 = Mth.clamp(fogG * shade1 * ripple0Hi, 0.0F, 1.0F);
                float b01 = Mth.clamp(fogB * shade1 * ripple0Hi, 0.0F, 1.0F);
                float r11 = Mth.clamp(fogR * shade1 * ripple1Hi, 0.0F, 1.0F);
                float g11 = Mth.clamp(fogG * shade1 * ripple1Hi, 0.0F, 1.0F);
                float b11 = Mth.clamp(fogB * shade1 * ripple1Hi, 0.0F, 1.0F);

                buf.addVertex(matrix, c0 * rad0, y0, s0 * rad0).setColor(r00, g00, b00, alpha0);
                buf.addVertex(matrix, c1 * rad0, y0, s1 * rad0).setColor(r10, g10, b10, alpha0);
                buf.addVertex(matrix, c1 * rad1, y1, s1 * rad1).setColor(r11, g11, b11, alpha1);
                buf.addVertex(matrix, c0 * rad1, y1, s0 * rad1).setColor(r01, g01, b01, alpha1);
            }
        }
        if (consumers instanceof MultiBufferSource.BufferSource bs) {
            bs.endBatch(GCRenderTypes.disasterTranslucent());
        }
    }

    /**
     * Slender translucent wind-shear wisps streaming in the wind vector so the player can
     * immediately read wind direction and gust velocity visually in 3D space.
     */
    private static void renderWindShearRibbons(
            @NotNull MultiBufferSource consumers,
            @NotNull Matrix4f matrix,
            double camX, double camY, double camZ,
            float partialTick,
            @NotNull DisasterVisualProfile profile,
            float intensity
    ) {
        boolean any = false;
        for (WindRibbon w : WIND_RIBBONS) {
            if (w.active) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        // Modulate wind/mist ribbons by live planetary daylight (never glow neon at midnight!)
        float light = Mth.clamp(ClientDisasterAtmosphere.getLastDayLight() + ClientDisasterAtmosphere.getFlashBrightness() * 0.35F, 0.24F, 1.0F);
        boolean cryo = profile.audioKind() == DisasterVisualProfile.AudioLoopKind.CRYO_WIND;
        boolean acid = profile.audioKind() == DisasterVisualProfile.AudioLoopKind.ACID_SIZZLE;
        float r = (acid ? 0.56F : (cryo ? 0.86F : 0.88F)) * light;
        float g = (acid ? 0.72F : (cryo ? 0.94F : 0.56F)) * light;
        float b = (acid ? 0.22F : (cryo ? 1.00F : 0.32F)) * light;

        VertexConsumer buf = consumers.getBuffer(GCRenderTypes.disasterTranslucent());
        for (WindRibbon w : WIND_RIBBONS) {
            if (!w.active) {
                continue;
            }
            float lifeFrac = (w.age + partialTick) / Math.max(1.0F, w.maxAge);
            float env = Mth.sin(Mth.clamp(lifeFrac, 0.0F, 1.0F) * Mth.PI);
            float a = w.alpha * env * intensity;
            if (a <= 0.008F) {
                continue;
            }
            double hx = w.x + w.vx * partialTick;
            double hz = w.z + w.vz * partialTick;
            double vLen = Math.hypot(w.vx, w.vz);
            if (vLen < 1.0E-4D) {
                continue;
            }
            double ux = w.vx / vLen;
            double uz = w.vz / vLen;

            float xHead = (float) (hx - camX);
            float yMid = (float) (w.y - camY);
            float zHead = (float) (hz - camZ);
            float xMid = (float) (hx - ux * (w.length * 0.45D) - camX);
            float zMid = (float) (hz - uz * (w.length * 0.45D) - camZ);
            float xTail = (float) (hx - ux * w.length - camX);
            float zTail = (float) (hz - uz * w.length - camZ);
            float hh = w.halfH;

            // Tapered 2-segment vertical ribbon (0 -> peak -> 0 alpha, silky wind streak!)
            buf.addVertex(matrix, xHead, yMid - hh * 0.25F, zHead).setColor(r, g, b, 0.0F);
            buf.addVertex(matrix, xHead, yMid + hh * 0.25F, zHead).setColor(r, g, b, 0.0F);
            buf.addVertex(matrix, xMid, yMid + hh, zMid).setColor(r, g, b, a);
            buf.addVertex(matrix, xMid, yMid - hh, zMid).setColor(r, g, b, a);

            buf.addVertex(matrix, xMid, yMid - hh, zMid).setColor(r, g, b, a);
            buf.addVertex(matrix, xMid, yMid + hh, zMid).setColor(r, g, b, a);
            buf.addVertex(matrix, xTail, yMid + hh * 0.2F, zTail).setColor(r, g, b, 0.0F);
            buf.addVertex(matrix, xTail, yMid - hh * 0.2F, zTail).setColor(r, g, b, 0.0F);
        }
        if (consumers instanceof MultiBufferSource.BufferSource bs) {
            bs.endBatch(GCRenderTypes.disasterTranslucent());
        }
    }

    /**
     * Multi-spectral CME Aurora curtains (continuous 2.5..7.0 curtain fade across CAT I..IV with
     * zero popping!) positioned high above terrain so curtains never clip mountains or towers.
     */
    private static void renderCmeAuroraCurtains(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            float timeSec,
            float intensity,
            float intensityScale
    ) {
        float norm = Mth.clamp((intensityScale - 0.55F) / 1.10F, 0.0F, 1.0F);
        float activeCurtains = Mth.lerp(norm, 2.5F, 7.0F);
        float peakAlpha = Mth.lerp(norm, 0.24F, 0.70F);
        int renderChunks = Math.max(4, net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance());
        float baseRadius = Mth.clamp(renderChunks * 14.5F + 24.0F, 92.0F, renderChunks * 28.0F);
        float radiusStep = Mth.clamp(renderChunks * 1.1F, 10.0F, 22.0F);
        int segs = 32;
        for (int r = 0; r < 7; r++) {
            float curtainWeight = Mth.clamp(activeCurtains - r, 0.0F, 1.0F);
            if (curtainWeight <= 0.01F) {
                continue;
            }
            float radius = baseRadius + r * radiusStep;
            float baseY = 58.0F + r * 9.0F;
            float height = 42.0F + (r % 2) * 18.0F + norm * 16.0F;
            float arcStart = -2.35F + r * 0.48F;
            float arcSpan = 2.9F + norm * 0.90F;
            float phase = r * 1.35F;

            // Authentic 557.7nm oxygen green, 630nm crimson, and ionized violet-cyan bands
            int palette = r % 3;
            float lowR = palette == 0 ? 0.20F : (palette == 1 ? 0.95F : 0.30F);
            float lowG = palette == 0 ? 0.92F : (palette == 1 ? 0.24F : 0.78F);
            float lowB = palette == 0 ? 0.56F : (palette == 1 ? 0.68F : 1.00F);
            float hiR = palette == 0 ? 0.62F : 0.90F;
            float hiG = palette == 0 ? 0.20F : 0.14F;
            float hiB = palette == 0 ? 0.85F : 0.48F;

            for (int i = 0; i < segs; i++) {
                float u0 = (float) i / (float) segs;
                float u1 = (float) (i + 1) / (float) segs;
                float a0 = arcStart + u0 * arcSpan;
                float a1 = arcStart + u1 * arcSpan;

                float und0 = Mth.sin(u0 * 9.5F + timeSec * 0.90F + phase) * 8.5F;
                float und1 = Mth.sin(u1 * 9.5F + timeSec * 0.90F + phase) * 8.5F;

                float fade0 = Mth.sin(u0 * Mth.PI);
                float fade1 = Mth.sin(u1 * Mth.PI);
                float ray0 = 0.58F + 0.42F * Mth.sin(u0 * 26.0F - timeSec * 1.9F + phase);
                float ray1 = 0.58F + 0.42F * Mth.sin(u1 * 26.0F - timeSec * 1.9F + phase);

                float alpha0 = intensity * peakAlpha * curtainWeight * fade0 * fade0 * ray0;
                float alpha1 = intensity * peakAlpha * curtainWeight * fade1 * fade1 * ray1;
                if (alpha0 < 0.005F && alpha1 < 0.005F) {
                    continue;
                }

                float r0 = radius + und0;
                float r1 = radius + und1;
                float x0 = Mth.cos(a0) * r0;
                float z0 = Mth.sin(a0) * r0;
                float x1 = Mth.cos(a1) * r1;
                float z1 = Mth.sin(a1) * r1;
                float yBot = baseY;
                float yTop = baseY + height;

                buf.addVertex(matrix, x0, yBot, z0).setColor(lowR, lowG, lowB, alpha0);
                buf.addVertex(matrix, x1, yBot, z1).setColor(lowR, lowG, lowB, alpha1);
                buf.addVertex(matrix, x1, yTop, z1).setColor(hiR, hiG, hiB, 0.0F);
                buf.addVertex(matrix, x0, yTop, z0).setColor(hiR, hiG, hiB, 0.0F);
            }
        }
    }

    private static void renderSkyBolides(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            float partialTick,
            float intensity
    ) {
        int renderChunks = Math.max(4, net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance());
        float skyRadius = Mth.clamp(renderChunks * 14.5F, 88.0F, renderChunks * 26.0F);
        // Angular-constant streak width so bolides never shrink into sub-pixel threads on 16-32ch!
        float halfWidth = skyRadius * 0.0068F;
        for (SkyBolide b : BOLIDES) {
            if (!b.active) {
                continue;
            }
            float lifeFrac = (b.age + partialTick) / Math.max(1.0F, b.maxAge);
            float fade = Mth.sin(Mth.clamp(lifeFrac, 0.0F, 1.0F) * Mth.PI);
            float alpha = fade * b.brightness * intensity * 0.94F;
            if (alpha <= 0.01F) {
                continue;
            }
            float az = b.azimuth + b.speedAz * partialTick;
            float el = b.startElev - b.speedEl * partialTick;
            float tailAz = az - b.speedAz * 6.5F;
            float tailEl = el + b.speedEl * 6.5F;

            float hx = Mth.cos(el) * Mth.cos(az) * skyRadius;
            float hy = Mth.sin(el) * skyRadius;
            float hz = Mth.cos(el) * Mth.sin(az) * skyRadius;

            float tx = Mth.cos(tailEl) * Mth.cos(tailAz) * skyRadius;
            float ty = Mth.sin(tailEl) * skyRadius;
            float tz = Mth.cos(tailEl) * Mth.sin(tailAz) * skyRadius;

            // Camera-perpendicular ribbon side vector: cross(dirFromCam, streakDir) -> always faces viewer even near zenith!
            float dx = tx - hx;
            float dy = ty - hy;
            float dz = tz - hz;
            float sx = hy * dz - hz * dy;
            float sy = hz * dx - hx * dz;
            float sz = hx * dy - hy * dx;
            float sLen = Mth.sqrt(sx * sx + sy * sy + sz * sz);
            if (sLen < 1.0E-4F) {
                continue;
            }
            float px = (sx / sLen) * halfWidth;
            float py = (sy / sLen) * halfWidth;
            float pz = (sz / sLen) * halfWidth;

            // Spectral meteor colors (Mg green-white, Na golden-amber, Fe orange-white)
            float hr = b.spectralType == 0 ? 0.82F : 1.00F;
            float hg = b.spectralType == 0 ? 1.00F : (b.spectralType == 1 ? 0.90F : 0.95F);
            float hb = b.spectralType == 0 ? 0.86F : (b.spectralType == 1 ? 0.54F : 0.78F);
            float tr = b.spectralType == 0 ? 0.28F : 1.00F;
            float tg = b.spectralType == 0 ? 0.88F : (b.spectralType == 1 ? 0.42F : 0.48F);
            float tb = b.spectralType == 0 ? 0.56F : 0.12F;

            buf.addVertex(matrix, hx - px, hy - py, hz - pz).setColor(hr, hg, hb, alpha);
            buf.addVertex(matrix, hx + px, hy + py, hz + pz).setColor(hr, hg, hb, alpha);
            buf.addVertex(matrix, tx + px * 0.14F, ty + py * 0.14F, tz + pz * 0.14F).setColor(tr, tg, tb, 0.0F);
            buf.addVertex(matrix, tx - px * 0.14F, ty - py * 0.14F, tz - pz * 0.14F).setColor(tr, tg, tb, 0.0F);
        }
    }

    private static void renderDeflectorBeam(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            @NotNull ActiveVfx vfx,
            double camX, double camY, double camZ,
            float partialTick
    ) {
        float life = 1.0F - Mth.clamp((vfx.age + partialTick) / Math.max(1.0F, vfx.maxAge), 0.0F, 1.0F);
        if (life <= 0.01F) {
            return;
        }
        float x1 = (float) (vfx.x1 - camX);
        float y1 = (float) (vfx.y1 - camY);
        float z1 = (float) (vfx.z1 - camZ);
        float x2 = (float) (vfx.x2 - camX);
        float y2 = (float) (vfx.y2 - camY);
        float z2 = (float) (vfx.z2 - camZ);

        emitCrossedBeam(buf, matrix, x1, y1, z1, x2, y2, z2, 0.30F * life, 0.18F, 0.85F, 1.0F, 0.65F * life);
        emitCrossedBeam(buf, matrix, x1, y1, z1, x2, y2, z2, 0.11F * life, 0.92F, 0.98F, 1.0F, 0.95F * life);

        float ringR = 0.6F + (1.0F - life) * 4.6F;
        emitHorizontalRing(buf, matrix, x2, y2, z2, ringR, ringR + 0.55F, 0.35F, 0.92F, 1.0F, 0.80F * life);
    }

    /**
     * Renders an expanding 3D incandescent fireball hemisphere + dual elevated shockwave rings
     * scaled to meteor size class (1..7) with Iris bloom-safe additive alpha.
     */
    private static void renderMeteorImpactVfx(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            @NotNull ActiveVfx vfx,
            double camX, double camY, double camZ,
            float partialTick
    ) {
        float progress = Mth.clamp((vfx.age + partialTick) / Math.max(1.0F, vfx.maxAge), 0.0F, 1.0F);
        float life = 1.0F - progress;
        if (life <= 0.01F) {
            return;
        }
        float size = Mth.clamp(vfx.scale, 1.0F, 7.0F);
        float cx = (float) (vfx.x1 - camX);
        float cy = (float) (vfx.y1 - camY);
        float cz = (float) (vfx.z1 - camZ);

        // 1. Expanding incandescent plasma fireball dome (first 65% of impact life)
        if (progress < 0.65F) {
            float domeLife = 1.0F - (progress / 0.65F);
            float domeRadius = (1.1F + size * 0.72F) * (0.35F + 0.85F * (1.0F - domeLife * domeLife));
            float domeAlpha = Math.min(0.42F, 0.42F * domeLife * domeLife);
            emitHemisphereDome(buf, matrix, cx, cy - 0.1F, cz, domeRadius, 1.0F, 0.55F + 0.35F * domeLife, 0.16F + 0.30F * domeLife, domeAlpha);
        }

        // 2. Dual elevated shockwave rings (inner fiery blast wave + outer high dust wave)
        float maxR = 5.5F + size * 3.1F;
        float outerR = 0.9F + progress * maxR;
        float innerR = Math.max(0.1F, outerR - (1.2F + size * 0.25F) * (0.4F + 0.6F * life));
        emitHorizontalRing(buf, matrix, cx, cy + 0.35F, cz, innerR, outerR, 1.0F, 0.62F, 0.22F, 0.65F * life * life);

        float upperR = 0.6F + progress * (maxR * 0.78F);
        float upperInner = Math.max(0.1F, upperR - 1.1F);
        emitHorizontalRing(buf, matrix, cx, cy + 1.0F + progress * (1.2F + size * 0.35F), cz, upperInner, upperR, 1.0F, 0.85F, 0.55F, 0.40F * life * life);
    }

    private static void emitHemisphereDome(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            float cx, float cy, float cz,
            float radius,
            float r, float g, float b, float a
    ) {
        if (a <= 0.005F) {
            return;
        }
        for (int ring = 0; ring < DOME_RINGS; ring++) {
            float y0 = cy + DOME_RING_Y[ring] * radius;
            float y1 = cy + DOME_RING_Y[ring + 1] * radius;
            float r0 = DOME_RING_R[ring] * radius;
            float r1 = DOME_RING_R[ring + 1] * radius;
            float a0 = a * (1.0F - (float) ring / (float) DOME_RINGS * 0.55F);
            float a1 = a * (1.0F - (float) (ring + 1) / (float) DOME_RINGS * 0.55F);

            for (int seg = 0; seg < DOME_SEGS; seg++) {
                float c0 = DOME_SEG_COS[seg];
                float s0 = DOME_SEG_SIN[seg];
                float c1 = DOME_SEG_COS[seg + 1];
                float s1 = DOME_SEG_SIN[seg + 1];

                buf.addVertex(matrix, cx + c0 * r0, y0, cz + s0 * r0).setColor(r, g, b, a0);
                buf.addVertex(matrix, cx + c1 * r0, y0, cz + s1 * r0).setColor(r, g, b, a0);
                buf.addVertex(matrix, cx + c1 * r1, y1, cz + s1 * r1).setColor(r, g, b, a1);
                buf.addVertex(matrix, cx + c0 * r1, y1, cz + s0 * r1).setColor(r, g, b, a1);
            }
        }
    }

    private static void renderJaggedBolt(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            @NotNull ActiveVfx vfx,
            double camX, double camY, double camZ,
            float partialTick,
            int segs,
            float halfW,
            float maxJitter,
            float r, float g, float b
    ) {
        float life = 1.0F - Mth.clamp((vfx.age + partialTick) / Math.max(1.0F, vfx.maxAge), 0.0F, 1.0F);
        if (life <= 0.01F) {
            return;
        }
        SCRATCH_RNG.setSeed(vfx.seed ^ ((vfx.age / 2) * 7919L));
        float startX = (float) (vfx.x1 - camX);
        float startY = (float) (vfx.y1 - camY);
        float startZ = (float) (vfx.z1 - camZ);
        float endX = (float) (vfx.x2 - camX);
        float endY = (float) (vfx.y2 - camY);
        float endZ = (float) (vfx.z2 - camZ);
        float prevX = startX;
        float prevY = startY;
        float prevZ = startZ;

        for (int i = 1; i <= segs; i++) {
            float f = (float) i / (float) segs;
            float jitter = i == segs ? 0.0F : maxJitter;
            float nx = Mth.lerp(f, startX, endX) + (SCRATCH_RNG.nextFloat() - 0.5F) * jitter;
            float ny = Mth.lerp(f, startY, endY) + (SCRATCH_RNG.nextFloat() - 0.5F) * jitter * 0.5F;
            float nz = Mth.lerp(f, startZ, endZ) + (SCRATCH_RNG.nextFloat() - 0.5F) * jitter;
            emitCrossedBeam(buf, matrix, prevX, prevY, prevZ, nx, ny, nz, halfW, r, g, b, 0.90F * life);
            prevX = nx;
            prevY = ny;
            prevZ = nz;
        }
    }

    private static void emitCrossedBeam(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float halfW,
            float r, float g, float b, float a
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4F) {
            return;
        }
        dx /= len;
        dy /= len;
        dz /= len;

        float ux = Math.abs(dy) < 0.95F ? -dz : 1.0F;
        float uy = 0.0F;
        float uz = Math.abs(dy) < 0.95F ? dx : 0.0F;
        float uLen = Mth.sqrt(ux * ux + uy * uy + uz * uz);
        ux = (ux / uLen) * halfW;
        uz = (uz / uLen) * halfW;

        float vx = (dy * uz - dz * uy);
        float vy = (dz * ux - dx * uz);
        float vz = (dx * uy - dy * ux);
        float vLen = Mth.sqrt(vx * vx + vy * vy + vz * vz);
        if (vLen > 1.0E-5F) {
            vx = (vx / vLen) * halfW;
            vy = (vy / vLen) * halfW;
            vz = (vz / vLen) * halfW;
        }

        buf.addVertex(matrix, x1 - ux, y1 - uy, z1 - uz).setColor(r, g, b, a);
        buf.addVertex(matrix, x1 + ux, y1 + uy, z1 + uz).setColor(r, g, b, a);
        buf.addVertex(matrix, x2 + ux, y2 + uy, z2 + uz).setColor(r, g, b, a);
        buf.addVertex(matrix, x2 - ux, y2 - uy, z2 - uz).setColor(r, g, b, a);

        buf.addVertex(matrix, x1 - vx, y1 - vy, z1 - vz).setColor(r, g, b, a);
        buf.addVertex(matrix, x1 + vx, y1 + vy, z1 + vz).setColor(r, g, b, a);
        buf.addVertex(matrix, x2 + vx, y2 + vy, z2 + vz).setColor(r, g, b, a);
        buf.addVertex(matrix, x2 - vx, y2 - vy, z2 - vz).setColor(r, g, b, a);
    }

    private static void emitHorizontalRing(
            @NotNull VertexConsumer buf,
            @NotNull Matrix4f matrix,
            float cx, float cy, float cz,
            float innerR, float outerR,
            float r, float g, float b, float a
    ) {
        int segs = 20;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0D / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0D / segs);
            float c0 = Mth.cos(a0);
            float s0 = Mth.sin(a0);
            float c1 = Mth.cos(a1);
            float s1 = Mth.sin(a1);

            buf.addVertex(matrix, cx + c0 * innerR, cy, cz + s0 * innerR).setColor(r, g, b, 0.0F);
            buf.addVertex(matrix, cx + c0 * outerR, cy, cz + s0 * outerR).setColor(r, g, b, a);
            buf.addVertex(matrix, cx + c1 * outerR, cy, cz + s1 * outerR).setColor(r, g, b, a);
            buf.addVertex(matrix, cx + c1 * innerR, cy, cz + s1 * innerR).setColor(r, g, b, 0.0F);
        }
    }
}
