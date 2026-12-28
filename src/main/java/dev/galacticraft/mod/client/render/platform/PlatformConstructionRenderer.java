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

package dev.galacticraft.mod.client.render.platform;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Allocation-free realistic staged construction renderer for Campus Labs and Platform Upgrades.
 *
 * <p>Replaces stretched translucent holograms with progressive bottom-up real-geometry assembly
 * (exact quad Y-clipping with linear UV interpolation so textures never squash), temporary
 * metallic scaffolding frames, catwalk work decks, caution barriers, corner strobe beacons,
 * and an active perimeter welding front.
 */
@Environment(EnvType.CLIENT)
public final class PlatformConstructionRenderer {
    // Normalized UVs into the 512x512 logical platform_atlas.png grid
    private static final float U_STEEL_0 = 8.0F / 512.0F;
    private static final float U_STEEL_1 = 40.0F / 512.0F;
    private static final float V_STEEL_0 = 72.0F / 512.0F;
    private static final float V_STEEL_1 = 104.0F / 512.0F;

    private static final float U_DARK_0 = 136.0F / 512.0F;
    private static final float U_DARK_1 = 184.0F / 512.0F;
    private static final float V_DARK_0 = 8.0F / 512.0F;
    private static final float V_DARK_1 = 40.0F / 512.0F;

    private static final float U_HAZARD_0 = 194.0F / 512.0F;
    private static final float U_HAZARD_1 = 254.0F / 512.0F;
    private static final float V_HAZARD_0 = 132.0F / 512.0F;
    private static final float V_HAZARD_1 = 156.0F / 512.0F;

    private static final float U_BEACON_0 = 114.0F / 512.0F;
    private static final float U_BEACON_1 = 126.0F / 512.0F;
    private static final float V_BEACON_0 = 210.0F / 512.0F;
    private static final float V_BEACON_1 = 222.0F / 512.0F;

    // Reusable scratch buffers for zero-alloc Sutherland-Hodgman quad Y-clipping (max 5 output vertices)
    private final float[] clipX = new float[6];
    private final float[] clipY = new float[6];
    private final float[] clipZ = new float[6];
    private final float[] clipU = new float[6];
    private final float[] clipV = new float[6];

    public void renderStagedConstruction(
            PlatformRuntimeModel model,
            double seconds,
            float rawFraction,
            boolean removing,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        float clamped = Mth.clamp(rawFraction, 0.0F, 1.0F);
        float buildFrac = removing ? (1.0F - clamped) : clamped;

        // Structure builds bottom-up over 0%..90% (final 10% strikes scaffolding cleanly).
        float structureFrac = Mth.clamp(buildFrac / 0.90F, 0.0F, 1.0F);
        float minY = model.minY();
        float maxY = Math.max(minY + 0.5F, model.maxY());
        float spanY = maxY - minY;
        float clipMaxY = minY + spanY * structureFrac + 0.04F;

        // Scaffolding erects quickly at start, stays up during active work, strikes in final 12%.
        float scaffoldPresence;
        if (!removing) {
            if (clamped < 0.08F) {
                scaffoldPresence = clamped / 0.08F;
            } else if (clamped > 0.88F) {
                scaffoldPresence = (1.0F - clamped) / 0.12F;
            } else {
                scaffoldPresence = 1.0F;
            }
        } else {
            if (clamped < 0.10F) {
                scaffoldPresence = clamped / 0.10F;
            } else if (clamped > 0.90F) {
                scaffoldPresence = (1.0F - clamped) / 0.10F;
            } else {
                scaffoldPresence = 1.0F;
            }
        }
        scaffoldPresence = Mth.clamp(scaffoldPresence, 0.0F, 1.0F);

        boolean allowMovingBones = structureFrac >= 0.72F;
        float movingDropOffset = allowMovingBones
                ? (1.0F - Mth.clamp((structureFrac - 0.72F) / 0.24F, 0.0F, 1.0F)) * 0.45F
                : 0.0F;

        float animTime = 0.0F;
        float duration = model.duration();
        int overlay = OverlayTexture.NO_OVERLAY;
        int[] roots = model.rootBoneIndices();

        // 1. Opaque real geometry clipped cleanly at clipMaxY (ZERO vertical squashing)
        VertexConsumer opaque = bufferSource.getBuffer(RenderType.entityCutoutNoCull(model.texture()));
        for (int i = 0; i < roots.length; i++) {
            this.renderClippedBoneTree(
                    model, roots[i], animTime, duration, poseStack, opaque,
                    packedLight, overlay, 0, clipMaxY, allowMovingBones, movingDropOffset
            );
        }

        // 2. Translucent glazing clipped cleanly at clipMaxY
        if (model.hasTranslucentQuads()) {
            VertexConsumer translucent = bufferSource.getBuffer(RenderType.entityTranslucent(model.texture()));
            for (int i = 0; i < roots.length; i++) {
                this.renderClippedBoneTree(
                        model, roots[i], animTime, duration, poseStack, translucent,
                        packedLight, overlay, 1, clipMaxY, allowMovingBones, movingDropOffset
                );
            }
        }

        // 3. Emissive displays/lights come alive only once upper stage (>= 65%) is wired
        if (model.hasEmissiveQuads() && structureFrac >= 0.65F) {
            VertexConsumer emissive = bufferSource.getBuffer(RenderType.entityCutoutNoCull(model.texture()));
            for (int i = 0; i < roots.length; i++) {
                this.renderClippedBoneTree(
                        model, roots[i], animTime, duration, poseStack, emissive,
                        LightTexture.FULL_BRIGHT, overlay, 2, clipMaxY, allowMovingBones, movingDropOffset
                );
            }
        }

        // 4. Temporary metallic scaffolding, caution barriers, catwalk work deck, corner beacons & welding seam
        if (scaffoldPresence > 0.02F) {
            this.renderScaffoldingAndWeldingFront(
                    model, seconds, clipMaxY, scaffoldPresence, removing, poseStack, bufferSource, packedLight
            );
        }
    }

    private void renderClippedBoneTree(
            PlatformRuntimeModel model,
            int boneIndex,
            float animTime,
            float duration,
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            int overlay,
            int pass,
            float clipMaxY,
            boolean allowMovingBones,
            float movingDropOffset
    ) {
        PlatformRuntimeModel.Bone bone = model.bones()[boneIndex];
        boolean isStatic = "static_structure".equals(bone.name);
        if (!isStatic && !allowMovingBones) {
            return;
        }

        boolean needsTransform = bone.hasOriginOffset || bone.hasRestRotation || (!isStatic && movingDropOffset > 0.001F);
        float boneClipY = clipMaxY;
        if (needsTransform) {
            poseStack.pushPose();
            float tx = bone.originX;
            float ty = bone.originY + (!isStatic ? movingDropOffset : 0.0F);
            float tz = bone.originZ;
            if (tx != 0.0F || ty != 0.0F || tz != 0.0F) {
                poseStack.translate(tx, ty, tz);
            }
            boneClipY = clipMaxY - ty;
            if (bone.rotZ != 0.0F) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(bone.rotZ));
            }
            if (bone.rotY != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(bone.rotY));
            }
            if (bone.rotX != 0.0F) {
                poseStack.mulPose(Axis.XP.rotationDegrees(bone.rotX));
            }
        }

        float[] quads = switch (pass) {
            case 1 -> bone.translucentQuads;
            case 2 -> bone.emissiveQuads;
            default -> bone.opaqueQuads;
        };
        if (quads.length > 0) {
            this.emitClippedQuads(quads, poseStack.last(), consumer, light, overlay, boneClipY);
        }

        int[] children = model.childIndices(boneIndex);
        for (int i = 0; i < children.length; i++) {
            this.renderClippedBoneTree(
                    model, children[i], animTime, duration, poseStack, consumer,
                    light, overlay, pass, boneClipY, allowMovingBones, 0.0F
            );
        }

        if (needsTransform) {
            poseStack.popPose();
        }
    }

    private void emitClippedQuads(
            float[] quads,
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int light,
            int overlay,
            float clipMaxY
    ) {
        Matrix4f mat = pose.pose();
        int len = quads.length;
        for (int i = 0; i + PlatformRuntimeModel.FLOATS_PER_QUAD <= len; i += PlatformRuntimeModel.FLOATS_PER_QUAD) {
            float y0 = quads[i + 1];
            float y1 = quads[i + 6];
            float y2 = quads[i + 11];
            float y3 = quads[i + 16];

            float qMinY = Math.min(Math.min(y0, y1), Math.min(y2, y3));
            if (qMinY >= clipMaxY) {
                continue;
            }
            float qMaxY = Math.max(Math.max(y0, y1), Math.max(y2, y3));
            float nx = quads[i + 20];
            float ny = quads[i + 21];
            float nz = quads[i + 22];

            if (qMaxY <= clipMaxY) {
                // Fast path: full opaque quad below work elevation
                for (int v = 0; v < 4; v++) {
                    int base = i + v * 5;
                    consumer.addVertex(mat, quads[base], quads[base + 1], quads[base + 2])
                            .setColor(255, 255, 255, 255)
                            .setUv(quads[base + 3], quads[base + 4])
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(pose, nx, ny, nz);
                }
                continue;
            }

            // Straddling quad: exact Sutherland-Hodgman clip against y <= clipMaxY
            int outCount = 0;
            for (int v = 0; v < 4; v++) {
                int cur = i + v * 5;
                int nxt = i + ((v + 1) & 3) * 5;
                float ax = quads[cur], ay = quads[cur + 1], az = quads[cur + 2], au = quads[cur + 3], av = quads[cur + 4];
                float bx = quads[nxt], by = quads[nxt + 1], bz = quads[nxt + 2], bu = quads[nxt + 3], bv = quads[nxt + 4];
                boolean aIn = ay <= clipMaxY;
                boolean bIn = by <= clipMaxY;
                if (aIn) {
                    this.clipX[outCount] = ax;
                    this.clipY[outCount] = ay;
                    this.clipZ[outCount] = az;
                    this.clipU[outCount] = au;
                    this.clipV[outCount] = av;
                    outCount++;
                }
                if (aIn != bIn) {
                    float dy = by - ay;
                    float t = Math.abs(dy) > 1.0E-6F ? Mth.clamp((clipMaxY - ay) / dy, 0.0F, 1.0F) : 0.0F;
                    this.clipX[outCount] = ax + (bx - ax) * t;
                    this.clipY[outCount] = clipMaxY;
                    this.clipZ[outCount] = az + (bz - az) * t;
                    this.clipU[outCount] = au + (bu - au) * t;
                    this.clipV[outCount] = av + (bv - av) * t;
                    outCount++;
                }
            }

            if (outCount == 3) {
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 0);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 1);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 2);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 2);
            } else if (outCount == 4) {
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 0);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 1);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 2);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 3);
            } else if (outCount >= 5) {
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 0);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 1);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 2);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 3);

                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 0);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 3);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 4);
                emitClipVertex(consumer, mat, pose, light, overlay, nx, ny, nz, 4);
            }
        }
    }

    private void emitClipVertex(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            int light,
            int overlay,
            float nx,
            float ny,
            float nz,
            int idx
    ) {
        consumer.addVertex(mat, this.clipX[idx], this.clipY[idx], this.clipZ[idx])
                .setColor(255, 255, 255, 255)
                .setUv(this.clipU[idx], this.clipV[idx])
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    private void renderScaffoldingAndWeldingFront(
            PlatformRuntimeModel model,
            double seconds,
            float clipMaxY,
            float scaffoldPresence,
            boolean removing,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        float margin = 0.35F;
        float x0 = model.minX() - margin;
        float x1 = model.maxX() + margin;
        float z0 = model.minZ() - margin;
        float z1 = model.maxZ() + margin;
        float baseY = Math.max(0.0F, model.minY());
        float fullTopY = Math.max(baseY + 1.8F, model.maxY() + 0.65F);
        float topY = baseY + (fullTopY - baseY) * scaffoldPresence;
        float spanX = Math.max(1.0F, x1 - x0);
        float spanZ = Math.max(1.0F, z1 - z0);
        float maxSpan = Math.max(spanX, spanZ);

        // Keep bay density balanced on both compact upgrades and massive 11x11 overlays
        int baysX = Mth.clamp(Math.round(spanX / (maxSpan > 14.0F ? 5.0F : 3.0F)), 1, 5);
        int baysZ = Mth.clamp(Math.round(spanZ / (maxSpan > 14.0F ? 5.0F : 3.0F)), 1, 5);
        float postR = 0.065F;
        float railR = 0.045F;

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int overlay = OverlayTexture.NO_OVERLAY;
        VertexConsumer solid = bufferSource.getBuffer(RenderType.entityCutoutNoCull(model.texture()));

        // Vertical scaffolding corner & perimeter poles
        for (int ix = 0; ix <= baysX; ix++) {
            float px = Mth.lerp((float) ix / baysX, x0, x1);
            emitBox(solid, mat, pose, px - postR, baseY, z0 - postR, px + postR, topY, z0 + postR, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 215, 222, 230, 255);
            emitBox(solid, mat, pose, px - postR, baseY, z1 - postR, px + postR, topY, z1 + postR, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 215, 222, 230, 255);
        }
        for (int iz = 1; iz < baysZ; iz++) {
            float pz = Mth.lerp((float) iz / baysZ, z0, z1);
            emitBox(solid, mat, pose, x0 - postR, baseY, pz - postR, x0 + postR, topY, pz + postR, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 215, 222, 230, 255);
            emitBox(solid, mat, pose, x1 - postR, baseY, pz - postR, x1 + postR, topY, pz + postR, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 215, 222, 230, 255);
        }

        // Horizontal ledger rails every 2.2 blocks + top collar rail
        float tierStep = maxSpan > 14.0F ? 3.2F : 2.2F;
        for (float ry = baseY + 1.8F; ry <= topY - 0.15F; ry += tierStep) {
            emitPerimeterRail(solid, mat, pose, x0, x1, z0, z1, ry - railR, ry + railR, railR, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 200, 210, 220, 255);
        }
        emitPerimeterRail(solid, mat, pose, x0, x1, z0, z1, topY - 0.09F, topY, railR * 1.15F, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, packedLight, overlay, 220, 228, 235, 255);

        // Ground-level yellow/black hazard caution barrier tape around the site perimeter
        float cautionY = Math.min(topY - 0.2F, baseY + 0.92F);
        if (cautionY > baseY + 0.25F) {
            emitPerimeterRail(solid, mat, pose, x0, x1, z0, z1, cautionY - 0.075F, cautionY + 0.075F, 0.03F, U_HAZARD_0, V_HAZARD_0, U_HAZARD_1, V_HAZARD_1, packedLight, overlay, 255, 255, 255, 255);
        }

        // Catwalk work-deck steel planks riding right below the active construction elevation clipMaxY
        if (topY > baseY + 0.65F) {
            float deckY = Mth.clamp(clipMaxY - 0.22F, baseY + 0.35F, topY - 0.25F);
            float deckW = 0.28F;
            emitBox(solid, mat, pose, x0, deckY - 0.05F, z0 - deckW, x1, deckY, z0 + 0.06F, U_DARK_0, V_DARK_0, U_DARK_1, V_DARK_1, packedLight, overlay, 185, 192, 200, 255);
            emitBox(solid, mat, pose, x0, deckY - 0.05F, z1 - 0.06F, x1, deckY, z1 + deckW, U_DARK_0, V_DARK_0, U_DARK_1, V_DARK_1, packedLight, overlay, 185, 192, 200, 255);
            emitBox(solid, mat, pose, x0 - deckW, deckY - 0.05F, z0, x0 + 0.06F, deckY, z1, U_DARK_0, V_DARK_0, U_DARK_1, V_DARK_1, packedLight, overlay, 185, 192, 200, 255);
            emitBox(solid, mat, pose, x1 - 0.06F, deckY - 0.05F, z0, x1 + deckW, deckY, z1, U_DARK_0, V_DARK_0, U_DARK_1, V_DARK_1, packedLight, overlay, 185, 192, 200, 255);
        }

        // Diagonal cross-bracing on the 4 outer corner bays (thin tilted ribbons)
        if (topY > baseY + 1.2F) {
            float braceEndY = Math.min(topY, baseY + tierStep);
            float bayW = spanX / baysX;
            float bayD = spanZ / baysZ;
            emitDiagonalBraceZ(solid, mat, pose, x0, x0 + bayW, baseY + 0.1F, braceEndY, z0, packedLight, overlay);
            emitDiagonalBraceZ(solid, mat, pose, x1 - bayW, x1, baseY + 0.1F, braceEndY, z1, packedLight, overlay);
            emitDiagonalBraceX(solid, mat, pose, z0, z0 + bayD, baseY + 0.1F, braceEndY, x1, packedLight, overlay);
            emitDiagonalBraceX(solid, mat, pose, z1 - bayD, z1, baseY + 0.1F, braceEndY, x0, packedLight, overlay);
        }

        // Emissive corner warning strobes + 2 orbiting welding torches (emitted BEFORE switching RenderType!)
        float strobe = 0.55F + 0.45F * Mth.sin((float) (seconds * 5.2));
        int beaconR = 255;
        int beaconG = Math.round((removing ? 110 : 180) * strobe);
        int beaconB = Math.round(35 * strobe);
        float bR = 0.11F;
        emitBox(solid, mat, pose, x0 - bR, topY, z0 - bR, x0 + bR, topY + 0.22F, z0 + bR, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, beaconR, beaconG, beaconB, 255);
        emitBox(solid, mat, pose, x1 - bR, topY, z0 - bR, x1 + bR, topY + 0.22F, z0 + bR, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, beaconR, beaconG, beaconB, 255);
        emitBox(solid, mat, pose, x0 - bR, topY, z1 - bR, x0 + bR, topY + 0.22F, z1 + bR, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, beaconR, beaconG, beaconB, 255);
        emitBox(solid, mat, pose, x1 - bR, topY, z1 - bR, x1 + bR, topY + 0.22F, z1 + bR, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, beaconR, beaconG, beaconB, 255);

        float weldMaxY = Math.max(baseY + 0.08F, topY - 0.12F);
        float weldY = Mth.clamp(clipMaxY, baseY + 0.08F, weldMaxY);
        float perim = 2.0F * (spanX + spanZ);
        for (int head = 0; head < 2; head++) {
            float dist = (float) ((seconds * 4.5 + head * (perim * 0.5)) % perim);
            float wx;
            float wz;
            if (dist < spanX) {
                wx = x0 + dist;
                wz = z0 + 0.18F;
            } else if (dist < spanX + spanZ) {
                wx = x1 - 0.18F;
                wz = z0 + (dist - spanX);
            } else if (dist < 2.0F * spanX + spanZ) {
                wx = x1 - (dist - spanX - spanZ);
                wz = z1 - 0.18F;
            } else {
                wx = x0 + 0.18F;
                wz = z1 - (dist - 2.0F * spanX - spanZ);
            }
            float flick = 0.09F + 0.05F * Math.abs(Mth.sin((float) (seconds * 27.0 + head * 3.1)));
            emitBox(solid, mat, pose, wx - flick, weldY - flick, wz - flick, wx + flick, weldY + flick, wz + flick, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, 255, 240, 175, 255);
        }

        // Thin translucent glowing welding front seam right at active elevation (safe final pass)
        int weldR = 255;
        int weldG = removing ? 130 : 205;
        int weldB = removing ? 55 : 110;
        VertexConsumer glow = bufferSource.getBuffer(RenderType.entityTranslucent(model.texture()));
        emitPerimeterRail(glow, mat, pose, x0 + 0.22F, x1 - 0.22F, z0 + 0.22F, z1 - 0.22F, weldY - 0.035F, weldY + 0.035F, 0.025F, U_BEACON_0, V_BEACON_0, U_BEACON_1, V_BEACON_1, LightTexture.FULL_BRIGHT, overlay, weldR, weldG, weldB, 175);
    }

    private static void emitPerimeterRail(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float x0,
            float x1,
            float z0,
            float z1,
            float y0,
            float y1,
            float thickness,
            float u0,
            float v0,
            float u1,
            float v1,
            int light,
            int overlay,
            int r,
            int g,
            int b,
            int a
    ) {
        emitBox(consumer, mat, pose, x0, y0, z0 - thickness, x1, y1, z0 + thickness, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitBox(consumer, mat, pose, x0, y0, z1 - thickness, x1, y1, z1 + thickness, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitBox(consumer, mat, pose, x0 - thickness, y0, z0, x0 + thickness, y1, z1, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitBox(consumer, mat, pose, x1 - thickness, y0, z0, x1 + thickness, y1, z1, u0, v0, u1, v1, light, overlay, r, g, b, a);
    }

    private static void emitDiagonalBraceZ(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float xa,
            float xb,
            float ya,
            float yb,
            float z,
            int light,
            int overlay
    ) {
        float w = 0.045F;
        // Forward diagonal
        emitQuad(consumer, mat, pose, xa, ya, z, xb, yb, z, xb, yb - w, z, xa, ya - w, z, 0, 0, 1, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, light, overlay, 195, 205, 215, 255);
        // Crossing diagonal
        emitQuad(consumer, mat, pose, xb, ya, z, xa, yb, z, xa, yb - w, z, xb, ya - w, z, 0, 0, 1, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, light, overlay, 195, 205, 215, 255);
    }

    private static void emitDiagonalBraceX(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float za,
            float zb,
            float ya,
            float yb,
            float x,
            int light,
            int overlay
    ) {
        float w = 0.045F;
        emitQuad(consumer, mat, pose, x, ya, za, x, yb, zb, x, yb - w, zb, x, ya - w, za, 1, 0, 0, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, light, overlay, 195, 205, 215, 255);
        emitQuad(consumer, mat, pose, x, ya, zb, x, yb, za, x, yb - w, za, x, ya - w, zb, 1, 0, 0, U_STEEL_0, V_STEEL_0, U_STEEL_1, V_STEEL_1, light, overlay, 195, 205, 215, 255);
    }

    private static void emitBox(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float x0,
            float y0,
            float z0,
            float x1,
            float y1,
            float z1,
            float u0,
            float v0,
            float u1,
            float v1,
            int light,
            int overlay,
            int r,
            int g,
            int b,
            int a
    ) {
        // North (-Z) & South (+Z)
        emitQuad(consumer, mat, pose, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitQuad(consumer, mat, pose, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1, light, overlay, r, g, b, a);
        // West (-X) & East (+X)
        emitQuad(consumer, mat, pose, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitQuad(consumer, mat, pose, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1, light, overlay, r, g, b, a);
        // Top (+Y) & Bottom (-Y)
        emitQuad(consumer, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, overlay, r, g, b, a);
        emitQuad(consumer, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, overlay, r, g, b, a);
    }

    private static void emitQuad(
            VertexConsumer consumer,
            Matrix4f mat,
            PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1,
            int light,
            int overlay,
            int r, int g, int b, int a
    ) {
        consumer.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        consumer.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
