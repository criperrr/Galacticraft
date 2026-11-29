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

package dev.galacticraft.mod.client.render.entity.rocket;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.api.rocket.assembly.RocketAssemblyGraph;
import dev.galacticraft.mod.content.rocket.part.RocketParachuteProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 100% Sodium / ImmediatelyFast / Iris compatible 3D parachute renderer for modular rockets and
 * detached stages. Renders command-module-specific canopy architectures (Vostok single conical,
 * NASA Probe Disk-Gap-Band, Gemini ringsail + pilot drogue, Apollo/Orion 3-canopy cluster,
 * Avionics Ring steerable ram-air parafoil wing(s), Stargarrison 4-canopy heavy quad & 7-canopy
 * colossal hex-crown arrays) with multi-ring curved gores, ripstop textures, Kevlar suspension
 * webs, metallic load-spreader rings, and aerodynamic sway.
 */
@Environment(EnvType.CLIENT)
public final class RocketParachuteRenderer {
    private static final ResourceLocation WHITE_TEX = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    private RocketParachuteRenderer() {
    }

    public static void renderForRocket(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource bufferSource,
            @NotNull RocketAssemblyGraph graph,
            float attachY,
            float timeSec,
            int packedLight
    ) {
        RocketParachuteProfile.ResolvedParachute resolved = RocketParachuteProfile.resolve(graph);
        RocketParachuteProfile profile = resolved.profile();
        float hullRadius = Math.max(0.35F, resolved.commandDiameter() * 0.42F);
        float r = resolved.canopyRadius();
        float h = resolved.riserHeight();

        poseStack.pushPose();
        poseStack.translate(0.0F, attachY, 0.0F);

        // Gentle aerodynamic pendulum sway
        float swayX = Mth.sin(timeSec * 1.35F) * 2.2F;
        float swayZ = Mth.cos(timeSec * 1.10F) * 1.8F;
        poseStack.mulPose(Axis.XP.rotationDegrees(swayX));
        poseStack.mulPose(Axis.ZP.rotationDegrees(swayZ));

        switch (profile) {
            case VOSTOK_CONICAL -> renderSingleConical(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, timeSec, packedLight
            );
            case PROBE_DISK_GAP_BAND -> renderDiskGapBand(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, timeSec, packedLight
            );
            case GEMINI_RINGSAIL_DROGUE -> renderGeminiWithDrogue(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, timeSec, packedLight
            );
            case ORION_TRIPLE_CLUSTER -> renderCanopyCluster(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, 3, 21.5F, false, false, timeSec, packedLight
            );
            case AVIONICS_PARAFOIL -> renderAvionicsParafoil(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, resolved.effectiveCanopies() >= 2, timeSec, packedLight
            );
            case STARGARRISON_QUAD_HEAVY -> renderCanopyCluster(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, 4, 24.0F, true, false, timeSec, packedLight
            );
            case STARGARRISON_HEPTA_COLOSSAL -> renderCanopyCluster(
                    poseStack, bufferSource, profile.texture(), hullRadius, r, h, 6, 26.5F, false, true, timeSec, packedLight
            );
            case STAGE_DROGUE -> renderForDetachedStage(
                    poseStack, bufferSource, hullRadius * 2.0F, 0.0F, timeSec, packedLight
            );
        }

        poseStack.popPose();
    }

    public static void renderForDetachedStage(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource bufferSource,
            float stageDiameter,
            float attachY,
            float timeSec,
            int packedLight
    ) {
        float hullRadius = Math.max(0.4F, stageDiameter * 0.42F);
        boolean twin = stageDiameter >= 5.0F;
        float canopyR = Math.clamp(stageDiameter * 0.62F, 1.8F, 3.8F);
        float riserH = Math.clamp(stageDiameter * 1.15F, 3.6F, 7.4F);

        poseStack.pushPose();
        poseStack.translate(0.0F, attachY, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(timeSec * 1.6F) * 2.6F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.cos(timeSec * 1.3F) * 2.2F));

        if (twin) {
            renderCanopyCluster(
                    poseStack,
                    bufferSource,
                    RocketParachuteProfile.STAGE_DROGUE.texture(),
                    hullRadius,
                    canopyR,
                    riserH,
                    2,
                    18.0F,
                    false,
                    false,
                    timeSec,
                    packedLight
            );
        } else {
            renderSingleConical(
                    poseStack,
                    bufferSource,
                    RocketParachuteProfile.STAGE_DROGUE.texture(),
                    hullRadius,
                    canopyR,
                    riserH,
                    timeSec,
                    packedLight
            );
        }

        poseStack.popPose();
    }

    private static void renderSingleConical(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float hullRadius,
            float canopyRadius,
            float riserHeight,
            float timeSec,
            int light
    ) {
        float swivelY = riserHeight * 0.32F;
        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nmat = poseStack.last().normal();

        // 4 anchor bridle straps from capsule rim to central swivel block
        for (int i = 0; i < 4; i++) {
            float ang = (float) (Math.PI * 0.5 * i + Math.PI * 0.25);
            float bx = Mth.cos(ang) * hullRadius * 0.62F;
            float bz = Mth.sin(ang) * hullRadius * 0.62F;
            emitCable(lineVc, mat, nmat, bx, 0.0F, bz, 0.0F, swivelY, 0.0F, 0.045F, 82, 88, 98, light);
        }
        emitSpreaderRing(lineVc, mat, nmat, swivelY, 0.18F, 0.12F, light);

        // 16 taut Kevlar suspension lines from swivel up to canopy skirt
        float skirtY = riserHeight;
        int lines = 16;
        for (int i = 0; i < lines; i++) {
            float ang = (float) (Math.PI * 2.0 * i / lines);
            float sx = Mth.cos(ang) * canopyRadius;
            float sz = Mth.sin(ang) * canopyRadius;
            emitCable(lineVc, mat, nmat, 0.0F, swivelY, 0.0F, sx, skirtY, sz, 0.026F, 212, 204, 184, light);
        }

        // Curved 16-gore conical-hemispherical canopy with subtle inflation breathing
        float breathe = 1.0F + 0.018F * Mth.sin(timeSec * 3.1F);
        VertexConsumer domeVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        emitCurvedDome(domeVc, mat, nmat, skirtY, canopyRadius * breathe, canopyRadius * 0.72F, 16, 6, true, light);
    }

    private static void renderDiskGapBand(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float hullRadius,
            float canopyRadius,
            float riserHeight,
            float timeSec,
            int light
    ) {
        float swivelY = riserHeight * 0.30F;
        float bandBotY = riserHeight;
        float bandTopY = riserHeight + canopyRadius * 0.26F;
        float gapTopY = bandTopY + canopyRadius * 0.18F;
        float diskCrownH = canopyRadius * 0.42F;

        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nmat = poseStack.last().normal();

        // 3-point Kevlar probe bridle harness
        for (int i = 0; i < 3; i++) {
            float ang = (float) (Math.PI * 2.0 * i / 3.0);
            float bx = Mth.cos(ang) * hullRadius * 0.72F;
            float bz = Mth.sin(ang) * hullRadius * 0.72F;
            emitCable(lineVc, mat, nmat, bx, 0.0F, bz, 0.0F, swivelY, 0.0F, 0.042F, 214, 178, 72, light);
        }
        emitSpreaderRing(lineVc, mat, nmat, swivelY, 0.16F, 0.11F, light);

        // 16 suspension lines + 16 visible radial gap-tapes spanning the open Disk-Gap-Band gap
        int segs = 16;
        float breathe = 1.0F + 0.015F * Mth.sin(timeSec * 3.8F);
        float bandR = canopyRadius * breathe;
        float diskRimR = canopyRadius * 0.91F * breathe;

        for (int i = 0; i < segs; i++) {
            float ang = (float) (Math.PI * 2.0 * i / segs);
            float c = Mth.cos(ang);
            float s = Mth.sin(ang);
            emitCable(lineVc, mat, nmat, 0.0F, swivelY, 0.0F, c * bandR, bandBotY, s * bandR, 0.025F, 218, 198, 146, light);
            // Taut radial gap-tape visible across the open sky gap between band and disk
            emitCable(lineVc, mat, nmat, c * bandR * 0.96F, bandTopY, s * bandR * 0.96F, c * diskRimR, gapTopY, s * diskRimR, 0.032F, 224, 180, 64, light);
        }

        VertexConsumer domeVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        // Lower stabilizing Band skirt (UV v: 0.72 .. 1.0)
        emitBandRing(domeVc, mat, nmat, bandBotY, bandTopY, bandR, bandR * 0.96F, 1.0F, 0.72F, segs, light);
        // Upper flat-domed Disk crown (UV v: 0.0 .. 0.56)
        emitDiskCrown(domeVc, mat, nmat, gapTopY, diskRimR, diskCrownH, segs, 0.0F, 0.56F, light);
    }

    private static void renderGeminiWithDrogue(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float hullRadius,
            float canopyRadius,
            float riserHeight,
            float timeSec,
            int light
    ) {
        renderSingleConical(poseStack, bufferSource, texture, hullRadius, canopyRadius, riserHeight, timeSec, light);

        // Trailing pilot drogue chute soaring above the main canopy apex vent
        float mainApexY = riserHeight + canopyRadius * 0.72F;
        float drogueTetherLen = 2.6F;
        float drogueR = canopyRadius * 0.34F;

        poseStack.pushPose();
        poseStack.translate(0.0F, mainApexY, 0.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(timeSec * 2.4F + 0.9F) * 5.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.cos(timeSec * 2.1F + 0.4F) * 4.5F));

        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nmat = poseStack.last().normal();

        float drogueSwivelY = drogueTetherLen * 0.42F;
        emitCable(lineVc, mat, nmat, 0.0F, 0.0F, 0.0F, 0.0F, drogueSwivelY, 0.0F, 0.038F, 88, 94, 106, light);
        for (int i = 0; i < 8; i++) {
            float ang = (float) (Math.PI * 2.0 * i / 8.0);
            emitCable(lineVc, mat, nmat, 0.0F, drogueSwivelY, 0.0F, Mth.cos(ang) * drogueR, drogueTetherLen, Mth.sin(ang) * drogueR, 0.022F, 220, 212, 194, light);
        }

        VertexConsumer domeVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        emitCurvedDome(domeVc, mat, nmat, drogueTetherLen, drogueR, drogueR * 0.68F, 12, 4, true, light);
        poseStack.popPose();
    }

    private static void renderCanopyCluster(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float hullRadius,
            float canopyRadius,
            float riserHeight,
            int ringCount,
            float cantDegrees,
            boolean withCenterDrogue,
            boolean withRaisedCenterCrown,
            float timeSec,
            int light
    ) {
        float spreaderY = Math.max(1.2F, riserHeight * 0.22F);
        float spreaderR = Math.max(0.32F, hullRadius * 0.32F);

        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f rootMat = poseStack.last().pose();
        Matrix3f rootNmat = poseStack.last().normal();

        // Heavy braided anchor cables from command hull rim to metallic load-spreader ring
        int anchorStraps = Math.max(4, ringCount);
        for (int i = 0; i < anchorStraps; i++) {
            float ang = (float) (Math.PI * 2.0 * i / anchorStraps);
            float c = Mth.cos(ang);
            float s = Mth.sin(ang);
            emitCable(lineVc, rootMat, rootNmat, c * hullRadius * 0.72F, 0.0F, s * hullRadius * 0.72F, c * spreaderR, spreaderY, s * spreaderR, 0.055F, 72, 78, 90, light);
        }
        emitSpreaderRing(lineVc, rootMat, rootNmat, spreaderY, spreaderR, 0.16F, light);

        // Ring of tilted outer canopies fanning cleanly outward without clipping
        float armLen = riserHeight - spreaderY;
        float phaseOffset = (ringCount == 4) ? 45.0F : 0.0F;
        for (int i = 0; i < ringCount; i++) {
            float azimuthDeg = phaseOffset + (360.0F * i) / ringCount;
            float indSway = Mth.sin(timeSec * 1.8F + i * 1.37F) * 1.9F;

            poseStack.pushPose();
            poseStack.translate(0.0F, spreaderY, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(azimuthDeg));
            poseStack.translate(spreaderR * 0.75F, 0.0F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(-(cantDegrees + indSway)));

            emitSubCanopyWithRiser(poseStack, bufferSource, texture, canopyRadius, armLen, timeSec + i * 0.5F, light);
            poseStack.popPose();
        }

        // Optional central raised stabilization drogue (Stargarrison 7x7) or huge central crown canopy (9x9/11x11)
        if (withCenterDrogue || withRaisedCenterCrown) {
            float centerR = withRaisedCenterCrown ? canopyRadius * 1.12F : canopyRadius * 0.58F;
            float centerLen = withRaisedCenterCrown ? armLen * 1.38F : armLen * 1.24F;
            poseStack.pushPose();
            poseStack.translate(0.0F, spreaderY, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(timeSec * 1.5F + 1.1F) * 1.6F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.cos(timeSec * 1.4F + 0.7F) * 1.6F));
            emitSubCanopyWithRiser(poseStack, bufferSource, texture, centerR, centerLen, timeSec + 2.3F, light);
            poseStack.popPose();
        }
    }

    private static void emitSubCanopyWithRiser(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float canopyRadius,
            float armLen,
            float timeSec,
            int light
    ) {
        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nmat = poseStack.last().normal();

        float swivelY = armLen * 0.40F;
        // Main braided riser strap from spreader hub to canopy confluence swivel
        emitCable(lineVc, mat, nmat, 0.0F, 0.0F, 0.0F, 0.0F, swivelY, 0.0F, 0.052F, 92, 96, 106, light);
        emitSpreaderRing(lineVc, mat, nmat, swivelY, 0.14F, 0.10F, light);

        // 12 radial Kevlar suspension lines fanning out to the canopy skirt
        int lines = 12;
        float breathe = 1.0F + 0.016F * Mth.sin(timeSec * 2.9F);
        float effR = canopyRadius * breathe;
        for (int i = 0; i < lines; i++) {
            float ang = (float) (Math.PI * 2.0 * i / lines);
            emitCable(lineVc, mat, nmat, 0.0F, swivelY, 0.0F, Mth.cos(ang) * effR, armLen, Mth.sin(ang) * effR, 0.026F, 214, 206, 186, light);
        }

        VertexConsumer domeVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        emitCurvedDome(domeVc, mat, nmat, armLen, effR, effR * 0.68F, 16, 6, true, light);
    }

    private static void renderAvionicsParafoil(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float hullRadius,
            float wingHalfSpan,
            float riserHeight,
            boolean twinWings,
            float timeSec,
            int light
    ) {
        float spreaderY = Math.max(1.0F, riserHeight * 0.22F);
        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        Matrix4f rootMat = poseStack.last().pose();
        Matrix3f rootNmat = poseStack.last().normal();

        // 4 harness straps from avionics ring up to control actuator bar
        float barHalfW = Math.max(0.45F, hullRadius * 0.55F);
        emitCable(lineVc, rootMat, rootNmat, -hullRadius * 0.65F, 0.0F, -hullRadius * 0.35F, -barHalfW, spreaderY, 0.0F, 0.048F, 76, 84, 96, light);
        emitCable(lineVc, rootMat, rootNmat, -hullRadius * 0.65F, 0.0F, hullRadius * 0.35F, -barHalfW, spreaderY, 0.0F, 0.048F, 76, 84, 96, light);
        emitCable(lineVc, rootMat, rootNmat, hullRadius * 0.65F, 0.0F, -hullRadius * 0.35F, barHalfW, spreaderY, 0.0F, 0.048F, 76, 84, 96, light);
        emitCable(lineVc, rootMat, rootNmat, hullRadius * 0.65F, 0.0F, hullRadius * 0.35F, barHalfW, spreaderY, 0.0F, 0.048F, 76, 84, 96, light);
        emitCable(lineVc, rootMat, rootNmat, -barHalfW, spreaderY, 0.0F, barHalfW, spreaderY, 0.0F, 0.075F, 64, 72, 84, light);

        float armLen = riserHeight - spreaderY;
        float chord = wingHalfSpan * 0.92F;
        if (twinWings) {
            for (int side = -1; side <= 1; side += 2) {
                poseStack.pushPose();
                poseStack.translate(side * barHalfW * 0.7F, spreaderY, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-side * 16.5F));
                poseStack.mulPose(Axis.XP.rotationDegrees(5.0F + Mth.sin(timeSec * 1.9F + side) * 2.0F));
                emitParafoilWingUnit(poseStack, bufferSource, texture, wingHalfSpan * 0.92F, chord * 0.92F, armLen, timeSec + side, light);
                poseStack.popPose();
            }
        } else {
            poseStack.pushPose();
            poseStack.translate(0.0F, spreaderY, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(6.5F + Mth.sin(timeSec * 1.8F) * 2.0F));
            emitParafoilWingUnit(poseStack, bufferSource, texture, wingHalfSpan, chord, armLen, timeSec, light);
            poseStack.popPose();
        }
    }

    /**
     * Emits a realistic 3D ram-air cambered airfoil parafoil wing with 9 inflated cells, arched
     * anhedral span, open intake cells along the leading edge, closed trailing edge, wingtip ribs,
     * and A/B/C/D cascade suspension lines converging into twin braided risers.
     */
    private static void emitParafoilWingUnit(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float halfSpan,
            float chord,
            float wingY,
            float timeSec,
            int light
    ) {
        int cells = 9;
        int chordSteps = 5;
        float thickness = chord * 0.21F;
        float archDrop = halfSpan * 0.22F;
        float flutter = 0.015F * Mth.sin(timeSec * 4.2F);

        // Airfoil normalized chord stations (0 = leading edge, 1 = trailing edge)
        float[] zNorm = {0.0F, 0.16F, 0.38F, 0.64F, 0.85F, 1.0F};
        float[] topH = {0.36F, 0.92F, 1.00F, 0.72F, 0.34F, 0.0F};
        float[] botH = {-0.14F, -0.05F, 0.02F, 0.04F, 0.02F, 0.0F};

        VertexConsumer wingVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        Matrix4f mat = poseStack.last().pose();
        Matrix3f nmat = poseStack.last().normal();

        // Spanwise + chordwise inflated cell surfaces (top cambered skin + bottom flatter skin)
        for (int c = 0; c < cells; c++) {
            // 2 sub-strips per cell so center of cell pillows cleanly upward
            for (int sub = 0; sub < 2; sub++) {
                float u0 = (c + sub * 0.5F) / cells;
                float u1 = (c + (sub + 1) * 0.5F) / cells;
                float s0 = u0 * 2.0F - 1.0F; // -1..1
                float s1 = u1 * 2.0F - 1.0F;
                float x0 = s0 * halfSpan;
                float x1 = s1 * halfSpan;
                float arch0 = -archDrop * s0 * s0;
                float arch1 = -archDrop * s1 * s1;
                float pil0 = (sub == 1) ? thickness * 0.18F : 0.0F;
                float pil1 = (sub == 0) ? thickness * 0.18F : 0.0F;

                for (int k = 0; k < chordSteps; k++) {
                    float v0 = zNorm[k];
                    float v1 = zNorm[k + 1];
                    float z0 = (v0 - 0.45F) * chord;
                    float z1 = (v1 - 0.45F) * chord;
                    float trailWave0 = (k == chordSteps) ? flutter : 0.0F;
                    float trailWave1 = (k + 1 == chordSteps) ? flutter : 0.0F;

                    // Top cambered surface
                    float yt00 = wingY + arch0 + topH[k] * thickness + pil0 + trailWave0;
                    float yt10 = wingY + arch1 + topH[k] * thickness + pil1 + trailWave0;
                    float yt11 = wingY + arch1 + topH[k + 1] * thickness + pil1 + trailWave1;
                    float yt01 = wingY + arch0 + topH[k + 1] * thickness + pil0 + trailWave1;
                    emitLitQuad(wingVc, mat, nmat, x0, yt00, z0, x1, yt10, z0, x1, yt11, z1, x0, yt01, z1, u0, v0, u1, v1, 255, 255, 255, light);

                    // Bottom surface (slightly cooler shaded interior feel)
                    float yb00 = wingY + arch0 + botH[k] * thickness;
                    float yb10 = wingY + arch1 + botH[k] * thickness;
                    float yb11 = wingY + arch1 + botH[k + 1] * thickness;
                    float yb01 = wingY + arch0 + botH[k + 1] * thickness;
                    emitLitQuad(wingVc, mat, nmat, x0, yb01, z1, x1, yb11, z1, x1, yb10, z0, x0, yb00, z0, u0, v1, u1, v0, 215, 220, 228, light);
                }
            }

            // Internal airfoil rib walls between cells (dark charcoal ribs visible inside open leading-edge mouths!)
            float uRib = (float) c / cells;
            float sRib = uRib * 2.0F - 1.0F;
            float xRib = sRib * halfSpan;
            float archRib = -archDrop * sRib * sRib;
            boolean outerEnd = (c == 0);
            int ribR = outerEnd ? 220 : 48;
            int ribG = outerEnd ? 110 : 54;
            int ribB = outerEnd ? 44 : 66;
            emitParafoilRib(wingVc, mat, nmat, xRib, wingY + archRib, chord, thickness, zNorm, topH, botH, uRib, ribR, ribG, ribB, light);
        }
        // Rightmost outer wingtip end-rib
        emitParafoilRib(wingVc, mat, nmat, halfSpan, wingY - archDrop, chord, thickness, zNorm, topH, botH, 1.0F, 220, 110, 44, light);

        // Twin braided risers + A/B/C/D cascade suspension lines + rear steering brake lines
        VertexConsumer lineVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(WHITE_TEX));
        float riserSplitY = wingY * 0.36F;
        float leftRiserX = -halfSpan * 0.24F;
        float rightRiserX = halfSpan * 0.24F;
        emitCable(lineVc, mat, nmat, 0.0F, 0.0F, 0.0F, leftRiserX, riserSplitY, 0.0F, 0.05F, 88, 94, 106, light);
        emitCable(lineVc, mat, nmat, 0.0F, 0.0F, 0.0F, rightRiserX, riserSplitY, 0.0F, 0.05F, 88, 94, 106, light);

        float[] attachChordFrac = {0.16F, 0.56F, 0.96F};
        for (int c = 0; c <= cells; c += 1) {
            if (c % 2 != 0 && c != cells) {
                continue;
            }
            float u = (float) c / cells;
            float s = u * 2.0F - 1.0F;
            float rx = s * halfSpan;
            float ry = wingY - archDrop * s * s;
            float baseRiserX = (s <= 0.0F) ? leftRiserX : rightRiserX;
            for (int row = 0; row < attachChordFrac.length; row++) {
                float rz = (attachChordFrac[row] - 0.45F) * chord;
                int cr = row == 2 ? 236 : 210;
                int cg = row == 2 ? 156 : 204;
                int cb = row == 2 ? 64 : 186;
                emitCable(lineVc, mat, nmat, baseRiserX, riserSplitY, 0.0F, rx, ry, rz, 0.022F, cr, cg, cb, light);
            }
        }
    }

    private static void emitParafoilRib(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float x,
            float baseY,
            float chord,
            float thickness,
            float[] zNorm,
            float[] topH,
            float[] botH,
            float u,
            int r,
            int g,
            int b,
            int light
    ) {
        for (int k = 0; k < zNorm.length - 1; k++) {
            float z0 = (zNorm[k] - 0.45F) * chord;
            float z1 = (zNorm[k + 1] - 0.45F) * chord;
            emitLitQuad(
                    vc, mat, nmat,
                    x, baseY + botH[k] * thickness, z0,
                    x, baseY + botH[k + 1] * thickness, z1,
                    x, baseY + topH[k + 1] * thickness, z1,
                    x, baseY + topH[k] * thickness, z0,
                    u, zNorm[k], u, zNorm[k + 1],
                    r, g, b, light
            );
        }
    }

    /**
     * Emits a multi-ring curved hemispherical/ringsail canopy with subtle gore inflation billowing,
     * proper per-quad surface normals, crisp 2-gore UV tiling, and a metallic apex vent collar.
     */
    private static void emitCurvedDome(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float skirtY,
            float radius,
            float domeHeight,
            int segs,
            int rings,
            boolean withApexVentCap,
            int light
    ) {
        float apexVentR = radius * 0.14F;
        for (int rIdx = 0; rIdx < rings; rIdx++) {
            float t0 = (float) rIdx / rings;       // 0 = apex vent, 1 = lower skirt
            float t1 = (float) (rIdx + 1) / rings;
            // Smooth hemispherical-conical aerospace profile (slightly fuller shoulder, subtle inward skirt tuck)
            float rad0 = Mth.lerp(Mth.sin(t0 * Mth.HALF_PI), apexVentR, radius) * (1.0F + 0.04F * Mth.sin(t0 * Mth.PI));
            float rad1 = Mth.lerp(Mth.sin(t1 * Mth.HALF_PI), apexVentR, radius) * (1.0F + 0.04F * Mth.sin(t1 * Mth.PI));
            float y0 = skirtY + domeHeight * Mth.cos(t0 * Mth.HALF_PI);
            float y1 = skirtY + domeHeight * Mth.cos(t1 * Mth.HALF_PI);

            for (int i = 0; i < segs; i++) {
                double a0 = (Math.PI * 2.0 * i) / segs;
                double aMid = (Math.PI * 2.0 * (i + 0.5)) / segs;
                double a1 = (Math.PI * 2.0 * (i + 1)) / segs;

                float uStart = (i % 2) * 0.5F;
                float uMid = uStart + 0.25F;
                float uEnd = uStart + 0.5F;

                // Subtle outward gore inflation pillowing at gore centerline
                float billow = 1.036F;
                float c0 = (float) Math.cos(a0);
                float s0 = (float) Math.sin(a0);
                float cm = (float) Math.cos(aMid);
                float sm = (float) Math.sin(aMid);
                float c1 = (float) Math.cos(a1);
                float s1 = (float) Math.sin(a1);

                emitLitQuad(
                        vc, mat, nmat,
                        c0 * rad1, y1, s0 * rad1,
                        cm * rad1 * billow, y1, sm * rad1 * billow,
                        cm * rad0 * billow, y0, sm * rad0 * billow,
                        c0 * rad0, y0, s0 * rad0,
                        uStart, t1, uMid, t0,
                        255, 255, 255, light
                );
                emitLitQuad(
                        vc, mat, nmat,
                        cm * rad1 * billow, y1, sm * rad1 * billow,
                        c1 * rad1, y1, s1 * rad1,
                        c1 * rad0, y0, s1 * rad0,
                        cm * rad0 * billow, y0, sm * rad0 * billow,
                        uMid, t1, uEnd, t0,
                        255, 255, 255, light
                );
            }
        }

        if (withApexVentCap) {
            float topY = skirtY + domeHeight;
            for (int i = 0; i < segs; i++) {
                double a0 = (Math.PI * 2.0 * i) / segs;
                double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
                float c0 = (float) Math.cos(a0);
                float s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1);
                float s1 = (float) Math.sin(a1);
                emitLitQuad(
                        vc, mat, nmat,
                        c0 * apexVentR, topY, s0 * apexVentR,
                        c1 * apexVentR, topY, s1 * apexVentR,
                        c1 * apexVentR * 0.45F, topY + 0.04F, s1 * apexVentR * 0.45F,
                        c0 * apexVentR * 0.45F, topY + 0.04F, s0 * apexVentR * 0.45F,
                        0.02F, 0.02F, 0.48F, 0.06F,
                        230, 234, 240, light
                );
            }
        }
    }

    private static void emitBandRing(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float botY,
            float topY,
            float botR,
            float topR,
            float vBot,
            float vTop,
            int segs,
            int light
    ) {
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float u0 = (i % 2) * 0.5F;
            float u1 = u0 + 0.5F;
            emitLitQuad(
                    vc, mat, nmat,
                    (float) Math.cos(a0) * botR, botY, (float) Math.sin(a0) * botR,
                    (float) Math.cos(a1) * botR, botY, (float) Math.sin(a1) * botR,
                    (float) Math.cos(a1) * topR, topY, (float) Math.sin(a1) * topR,
                    (float) Math.cos(a0) * topR, topY, (float) Math.sin(a0) * topR,
                    u0, vBot, u1, vTop,
                    255, 255, 255, light
            );
        }
    }

    private static void emitDiskCrown(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float baseY,
            float rimR,
            float crownH,
            int segs,
            float vApex,
            float vRim,
            int light
    ) {
        int rings = 4;
        float ventR = rimR * 0.16F;
        for (int rIdx = 0; rIdx < rings; rIdx++) {
            float t0 = (float) rIdx / rings;
            float t1 = (float) (rIdx + 1) / rings;
            float r0 = Mth.lerp(t0, ventR, rimR);
            float r1 = Mth.lerp(t1, ventR, rimR);
            // Flatter supersonic Disk-Gap-Band dome curvature
            float y0 = baseY + crownH * (1.0F - t0 * t0);
            float y1 = baseY + crownH * (1.0F - t1 * t1);
            float vt0 = Mth.lerp(t0, vApex, vRim);
            float vt1 = Mth.lerp(t1, vApex, vRim);

            for (int i = 0; i < segs; i++) {
                double a0 = (Math.PI * 2.0 * i) / segs;
                double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
                float u0 = (i % 2) * 0.5F;
                float u1 = u0 + 0.5F;
                emitLitQuad(
                        vc, mat, nmat,
                        (float) Math.cos(a0) * r1, y1, (float) Math.sin(a0) * r1,
                        (float) Math.cos(a1) * r1, y1, (float) Math.sin(a1) * r1,
                        (float) Math.cos(a1) * r0, y0, (float) Math.sin(a1) * r0,
                        (float) Math.cos(a0) * r0, y0, (float) Math.sin(a0) * r0,
                        u0, vt1, u1, vt0,
                        255, 255, 255, light
                );
            }
        }
    }

    private static void emitSpreaderRing(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float y,
            float radius,
            float height,
            int light
    ) {
        int segs = 8;
        float halfH = height * 0.5F;
        for (int i = 0; i < segs; i++) {
            double a0 = (Math.PI * 2.0 * i) / segs;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            emitLitQuad(
                    vc, mat, nmat,
                    x0, y - halfH, z0,
                    x1, y - halfH, z1,
                    x1, y + halfH, z1,
                    x0, y + halfH, z0,
                    0.0F, 0.0F, 1.0F, 1.0F,
                    118, 128, 144, light
            );
        }
    }

    /**
     * Emits a 3D double-crossed cable ribbon between {@code (x0, y0, z0)} and {@code (x1, y1, z1)}
     * so suspension lines and risers remain crisp from every camera angle without GL line aliasing.
     */
    private static void emitCable(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float halfWidth,
            int r, int g, int b,
            int light
    ) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4F) {
            return;
        }
        Vector3f dir = new Vector3f(dx / len, dy / len, dz / len);
        Vector3f ref = Math.abs(dir.y) < 0.92F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
        Vector3f perpA = new Vector3f(dir).cross(ref).normalize().mul(halfWidth);
        Vector3f perpB = new Vector3f(dir).cross(perpA).normalize().mul(halfWidth);

        emitLitQuad(
                vc, mat, nmat,
                x0 - perpA.x, y0 - perpA.y, z0 - perpA.z,
                x0 + perpA.x, y0 + perpA.y, z0 + perpA.z,
                x1 + perpA.x, y1 + perpA.y, z1 + perpA.z,
                x1 - perpA.x, y1 - perpA.y, z1 - perpA.z,
                0.0F, 0.0F, 1.0F, 1.0F,
                r, g, b, light
        );
        emitLitQuad(
                vc, mat, nmat,
                x0 - perpB.x, y0 - perpB.y, z0 - perpB.z,
                x0 + perpB.x, y0 + perpB.y, z0 + perpB.z,
                x1 + perpB.x, y1 + perpB.y, z1 + perpB.z,
                x1 - perpB.x, y1 - perpB.y, z1 - perpB.z,
                0.0F, 0.0F, 1.0F, 1.0F,
                r, g, b, light
        );
    }

    private static void emitLitQuad(
            VertexConsumer vc,
            Matrix4f mat,
            Matrix3f nmat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float u0, float v0,
            float u1, float v1,
            int r, int g, int b,
            int light
    ) {
        float ux = x1 - x0;
        float uy = y1 - y0;
        float uz = z1 - z0;
        float vx = x3 - x0;
        float vy = y3 - y0;
        float vz = z3 - z0;
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float nlen = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen > 1.0E-5F) {
            nx /= nlen;
            ny /= nlen;
            nz /= nlen;
        } else {
            nx = 0.0F;
            ny = 1.0F;
            nz = 0.0F;
        }
        Vector3f n = new Vector3f(nx, ny, nz).mul(nmat).normalize();

        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, 255).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, 255).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, 255).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, 255).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
    }
}
