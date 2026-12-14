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

package dev.galacticraft.mod.client.render.astro;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Physically inspired 3D planetary ring arch renderer for ringed gas/ice giants
 * (Saturn and Uranus) as viewed from within their atmosphere or high orbit.
 *
 * Features:
 * - Full horizon-to-horizon arched ring bands with authentic radial structure
 *   (Saturn's C, B, Cassini Division, A, and Encke Gap; Uranus's narrow icy ringlets)
 * - Dynamic planetary umbra/penumbra shadow cast onto the rings according to solar angle
 * - Atmospheric extinction near the horizon and smooth tinting/clarification with altitude
 */
public class PlanetaryRingSkyRenderer {
    public static final RingProfile SATURN = new RingProfile(
            38.0F,  // Tilt from zenith (peaks ~52 deg above horizon — iconic sweeping Saturnian arch)
            18.0F,  // Azimuth orientation
            new RingBand[]{
                    // C Ring (inner crepe ring - faint dusty veil)
                    new RingBand(0.00F, 0.20F, 0.72F, 0.64F, 0.50F, 0.22F, 6),
                    // B Ring (brightest, densest icy band with subtle ringlets)
                    new RingBand(0.20F, 0.56F, 0.98F, 0.90F, 0.74F, 0.86F, 12),
                    // Cassini Division (dark translucent gap where stars shine through)
                    new RingBand(0.56F, 0.64F, 0.45F, 0.40F, 0.32F, 0.04F, 2),
                    // A Ring inner
                    new RingBand(0.64F, 0.86F, 0.88F, 0.81F, 0.67F, 0.66F, 8),
                    // Encke Gap
                    new RingBand(0.86F, 0.89F, 0.50F, 0.45F, 0.36F, 0.06F, 2),
                    // A Ring outer + F Ring edge
                    new RingBand(0.89F, 1.00F, 0.82F, 0.75F, 0.62F, 0.50F, 4)
            },
            24.0F, // Angular band width across the sky dome (degrees)
            135.0F // Ring arch sky radius
    );

    public static final RingProfile URANUS = new RingProfile(
            14.0F,  // Steep near-vertical arch (peaks ~76 deg above horizon due to Uranus's 97.8 deg axial tilt)
            -35.0F,
            new RingBand[]{
                    new RingBand(0.00F, 0.14F, 0.62F, 0.88F, 0.96F, 0.22F, 3),
                    new RingBand(0.14F, 0.36F, 0.55F, 0.82F, 0.92F, 0.04F, 2),
                    new RingBand(0.36F, 0.52F, 0.70F, 0.93F, 1.00F, 0.34F, 4),
                    new RingBand(0.52F, 0.78F, 0.55F, 0.82F, 0.92F, 0.03F, 2),
                    new RingBand(0.78F, 1.00F, 0.78F, 0.96F, 1.00F, 0.46F, 4)
            },
            10.0F,
            140.0F
    );

    private static final int ARC_SEGMENTS = 96;
    private static final float[] COS_ARC = new float[ARC_SEGMENTS + 1];
    private static final float[] SIN_ARC = new float[ARC_SEGMENTS + 1];

    static {
        for (int i = 0; i <= ARC_SEGMENTS; i++) {
            float a = ((float) i / ARC_SEGMENTS) * Mth.TWO_PI;
            COS_ARC[i] = Mth.cos(a);
            SIN_ARC[i] = Mth.sin(a);
        }
    }

    private static final Matrix4f SCRATCH_MATRIX = new Matrix4f();
    private static VertexBuffer cachedBuffer = null;
    private static RingProfile cachedProfile = null;
    private static float cachedCelestialAngle = Float.NaN;
    private static float cachedSpaceProgress = Float.NaN;
    private static float cachedAtmR = Float.NaN;
    private static float cachedAtmG = Float.NaN;
    private static float cachedAtmB = Float.NaN;
    private static float cachedTransmittance = Float.NaN;

    public static void closeBuffers() {
        if (cachedBuffer != null) {
            VertexBuffer toClose = cachedBuffer;
            cachedBuffer = null;
            if (RenderSystem.isOnRenderThread()) {
                toClose.close();
            } else {
                RenderSystem.recordRenderCall(toClose::close);
            }
        }
        cachedProfile = null;
        cachedCelestialAngle = Float.NaN;
    }

    public static void render(
            PoseStack basePoseStack,
            RingProfile profile,
            float celestialAngle,
            float spaceProgress,
            float atmR, float atmG, float atmB
    ) {
        render(basePoseStack, profile, celestialAngle, spaceProgress, atmR, atmG, atmB, 1.0F);
    }

    /** Slight natural orbital inclination kept in high space so rings stay graceful rather than rigidly vertical. */
    public static final float ORBITAL_RESIDUAL_TILT_DEG = 10.0F;

    /**
     * Smoothly transitions the ring arch tilt from its atmospheric angle toward a gentle near-vertical
     * orbital inclination ({@link #ORBITAL_RESIDUAL_TILT_DEG}) as the player ascends into space.
     * Uses a single linear blend over the caller's already-smoothstepped {@code spaceProgress} to avoid
     * abrupt mid-ascent rotation snaps.
     */
    public static float computeEffectiveTiltDeg(RingProfile profile, float spaceProgress) {
        if (profile == null) {
            return 0.0F;
        }
        float t = Mth.clamp(spaceProgress, 0.0F, 1.0F);
        float targetTilt = Math.min(profile.tiltDeg, ORBITAL_RESIDUAL_TILT_DEG);
        return Mth.lerp(t, profile.tiltDeg, targetTilt);
    }

    /**
     * Smoothly aligns the ring azimuth toward {@code 0 deg} as the player ascends into orbit so the
     * rings frame the planet cleanly rather than cutting diagonally across a corner.
     */
    public static float computeEffectiveAzimuthDeg(RingProfile profile, float spaceProgress) {
        if (profile == null) {
            return 0.0F;
        }
        float t = Mth.clamp(spaceProgress, 0.0F, 1.0F);
        return Mth.lerp(t, profile.azimuthDeg, 0.0F);
    }

    public static void render(
            PoseStack basePoseStack,
            RingProfile profile,
            float celestialAngle,
            float spaceProgress,
            float atmR, float atmG, float atmB,
            float opticalTransmittance
    ) {
        if (profile == null || opticalTransmittance <= 0.01F) {
            return;
        }

        float effectiveAzimuthDeg = computeEffectiveAzimuthDeg(profile, spaceProgress);
        float effectiveTiltDeg = computeEffectiveTiltDeg(profile, spaceProgress);

        SCRATCH_MATRIX.set(basePoseStack.last().pose())
                .rotateY(effectiveAzimuthDeg * Mth.DEG_TO_RAD)
                .rotateX(effectiveTiltDeg * Mth.DEG_TO_RAD);

        boolean needsRebuild = cachedBuffer == null
                || cachedProfile != profile
                || Float.isNaN(cachedCelestialAngle)
                || Math.abs(celestialAngle - cachedCelestialAngle) > 0.0005F
                || Math.abs(spaceProgress - cachedSpaceProgress) > 0.005F
                || Math.abs(opticalTransmittance - cachedTransmittance) > 0.005F
                || Math.abs(atmR - cachedAtmR) > 0.01F
                || Math.abs(atmG - cachedAtmG) > 0.01F
                || Math.abs(atmB - cachedAtmB) > 0.01F;

        if (needsRebuild) {
            MeshData mesh = buildRingMesh(profile, celestialAngle, spaceProgress, effectiveTiltDeg, atmR, atmG, atmB, opticalTransmittance);
            if (mesh == null) {
                return;
            }
            if (cachedBuffer == null) {
                cachedBuffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
            }
            cachedBuffer.bind();
            cachedBuffer.upload(mesh);
            VertexBuffer.unbind();
            cachedProfile = profile;
            cachedCelestialAngle = celestialAngle;
            cachedSpaceProgress = spaceProgress;
            cachedAtmR = atmR;
            cachedAtmG = atmG;
            cachedAtmB = atmB;
            cachedTransmittance = opticalTransmittance;
        }

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        try {
            var shader = GameRenderer.getPositionColorShader();
            if (shader != null && cachedBuffer != null) {
                cachedBuffer.bind();
                cachedBuffer.drawWithShader(SCRATCH_MATRIX, RenderSystem.getProjectionMatrix(), shader);
                VertexBuffer.unbind();
            }
        } finally {
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
        }
    }

    private static MeshData buildRingMesh(
            RingProfile profile,
            float celestialAngle,
            float spaceProgress,
            float effectiveTiltDeg,
            float atmR, float atmG, float atmB,
            float opticalTransmittance
    ) {
        // Solar phase angle along the ring arc for casting the planet's own shadow across the rings
        float antiSolarAngleRad = (celestialAngle * Mth.TWO_PI) + Mth.PI;
        float antiSolarX = Mth.sin(antiSolarAngleRad);
        float antiSolarY = Mth.cos(antiSolarAngleRad);

        // Atmospheric scattering tint weakens smoothly as player ascends into space
        float atmosphereFactor = 1.0F - spaceProgress;
        float dayFactor = Mth.clamp(Mth.cos(celestialAngle * Mth.TWO_PI) * 1.8F + 0.55F, 0.22F, 1.0F);
        float ringGlobalBrightness = Mth.lerp(spaceProgress, 0.68F + 0.32F * dayFactor, 1.0F);
        float cosTilt = Mth.cos(effectiveTiltDeg * Mth.DEG_TO_RAD);

        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        // Flatten all sub-bands into concentric radial strips for crisp Cassini/Encke gaps and fine ringlets
        for (RingBand band : profile.bands) {
            int subSteps = Math.max(1, band.radialSteps);
            for (int s = 0; s < subSteps; s++) {
                float f0 = Mth.lerp((float) s / subSteps, band.innerFrac, band.outerFrac);
                float f1 = Mth.lerp((float) (s + 1) / subSteps, band.innerFrac, band.outerFrac);
                float fMid = 0.5F * (f0 + f1);

                // Subtle fine ringlet texture modulation
                float ringletMod = 0.88F + 0.12F * Mth.sin(fMid * 95.0F) * Mth.cos(fMid * 37.0F);
                // Softly feather inner/outer extreme edges of the whole ring system
                float edgeFeather0 = Mth.clamp(f0 * 14.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - f0) * 14.0F, 0.0F, 1.0F);
                float edgeFeather1 = Mth.clamp(f1 * 14.0F, 0.0F, 1.0F) * Mth.clamp((1.0F - f1) * 14.0F, 0.0F, 1.0F);

                float lat0 = (f0 - 0.5F) * profile.angularWidthDeg * Mth.DEG_TO_RAD;
                float lat1 = (f1 - 0.5F) * profile.angularWidthDeg * Mth.DEG_TO_RAD;

                float rCosLat0 = profile.radius * Mth.cos(lat0);
                float z0 = profile.radius * Mth.sin(lat0);
                float rCosLat1 = profile.radius * Mth.cos(lat1);
                float z1 = profile.radius * Mth.sin(lat1);

                // Blend ring ice color with subtle atmospheric scattering tint when below cloud top
                float atmBlend = atmosphereFactor * 0.28F;
                float baseR = Mth.lerp(atmBlend, band.r * ringletMod, atmR);
                float baseG = Mth.lerp(atmBlend, band.g * ringletMod, atmG);
                float baseB = Mth.lerp(atmBlend, band.b * ringletMod, atmB);

                for (int i = 0; i < ARC_SEGMENTS; i++) {
                    float cosA0 = COS_ARC[i];
                    float sinA0 = SIN_ARC[i];
                    float cosA1 = COS_ARC[i + 1];
                    float sinA1 = SIN_ARC[i + 1];

                    // Compute horizon extinction & planet umbra shadow for both arc angles
                    float vis0 = computeArcVisibility(sinA0, cosTilt, atmosphereFactor);
                    float vis1 = computeArcVisibility(sinA1, cosTilt, atmosphereFactor);
                    if (vis0 <= 0.002F && vis1 <= 0.002F) {
                        continue;
                    }

                    float x00 = rCosLat0 * cosA0;
                    float y00 = rCosLat0 * sinA0;
                    float x10 = rCosLat0 * cosA1;
                    float y10 = rCosLat0 * sinA1;
                    float x11 = rCosLat1 * cosA1;
                    float y11 = rCosLat1 * sinA1;
                    float x01 = rCosLat1 * cosA0;
                    float y01 = rCosLat1 * sinA0;

                    float shadow0 = computePlanetShadow(cosA0, sinA0, antiSolarX, antiSolarY);
                    float shadow1 = computePlanetShadow(cosA1, sinA1, antiSolarX, antiSolarY);

                    float light0 = ringGlobalBrightness * shadow0;
                    float light1 = ringGlobalBrightness * shadow1;

                    float alpha00 = Mth.clamp(band.alpha * edgeFeather0 * vis0 * (0.35F + 0.65F * shadow0) * opticalTransmittance, 0.0F, 0.95F);
                    float alpha10 = Mth.clamp(band.alpha * edgeFeather0 * vis1 * (0.35F + 0.65F * shadow1) * opticalTransmittance, 0.0F, 0.95F);
                    float alpha11 = Mth.clamp(band.alpha * edgeFeather1 * vis1 * (0.35F + 0.65F * shadow1) * opticalTransmittance, 0.0F, 0.95F);
                    float alpha01 = Mth.clamp(band.alpha * edgeFeather1 * vis0 * (0.35F + 0.65F * shadow0) * opticalTransmittance, 0.0F, 0.95F);

                    float r0 = Mth.clamp(baseR * light0, 0.0F, 1.0F);
                    float g0 = Mth.clamp(baseG * light0, 0.0F, 1.0F);
                    float b0 = Mth.clamp(baseB * light0, 0.0F, 1.0F);

                    float r1 = Mth.clamp(baseR * light1, 0.0F, 1.0F);
                    float g1 = Mth.clamp(baseG * light1, 0.0F, 1.0F);
                    float b1 = Mth.clamp(baseB * light1, 0.0F, 1.0F);

                    // Triangle 1
                    bb.addVertex(x00, y00, z0).setColor(r0, g0, b0, alpha00);
                    bb.addVertex(x10, y10, z0).setColor(r1, g1, b1, alpha10);
                    bb.addVertex(x11, y11, z1).setColor(r1, g1, b1, alpha11);

                    // Triangle 2
                    bb.addVertex(x00, y00, z0).setColor(r0, g0, b0, alpha00);
                    bb.addVertex(x11, y11, z1).setColor(r1, g1, b1, alpha11);
                    bb.addVertex(x01, y01, z1).setColor(r0, g0, b0, alpha01);
                }
            }
        }

        return bb.build();
    }

    /**
     * Fades ring segments smoothly near and below the atmospheric horizon (airmass extinction),
     * while allowing the full 360-degree ring to become visible once in high space orbit.
     */
    private static float computeArcVisibility(float sinA, float cosTilt, float atmosphereFactor) {
        // Approximate world-space elevation of this ring point after X-axis tilt
        float worldY = sinA * cosTilt;
        float horizonFade = Mth.clamp((worldY + 0.08F) / 0.28F, 0.0F, 1.0F);
        // In deep space (atmosphereFactor -> 0), the full ring arch wraps around cleanly
        return Mth.lerp(atmosphereFactor, 1.0F, horizonFade);
    }

    /**
     * Computes the planet's own shadow (umbra + soft penumbra) cast onto the rings.
     * Returns 1.0 in full sunlight and ~0.08 inside the planetary umbra.
     */
    private static float computePlanetShadow(float cosA, float sinA, float antiSolarX, float antiSolarY) {
        float dot = cosA * antiSolarX + sinA * antiSolarY;
        // Shadow cone spans roughly +/- 22 deg around the anti-solar point on the ring
        float umbraEdge = 0.927F;     // cos(22 deg)
        float penumbraEdge = 0.875F;  // cos(29 deg)
        if (dot <= penumbraEdge) {
            return 1.0F;
        }
        if (dot >= umbraEdge) {
            return 0.08F;
        }
        float t = (dot - penumbraEdge) / (umbraEdge - penumbraEdge);
        // Smoothstep penumbra transition
        t = t * t * (3.0F - 2.0F * t);
        return Mth.lerp(t, 1.0F, 0.08F);
    }

    public record RingProfile(
            float tiltDeg,
            float azimuthDeg,
            RingBand[] bands,
            float angularWidthDeg,
            float radius
    ) {
    }

    public record RingBand(
            float innerFrac,
            float outerFrac,
            float r, float g, float b,
            float alpha,
            int radialSteps
    ) {
    }
}
