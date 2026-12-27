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
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Predicate;

/**
 * Reusable zero-allocation runtime 3D platform renderer used by secondary platform BERs
 * ({@code LandingPadTerminalBlockEntityRenderer} and {@code VehiclePadTerminalBlockEntityRenderer}).
 *
 * <p>Renders opaque, translucent, and full-bright emissive ({@link LightTexture#FULL_BRIGHT})
 * passes using standard Minecraft {@link RenderType} buffers for 100% Sodium 0.6 / Iris
 * compatibility, plus color-coded lateral perimeter I/O port indicators.
 */
@Environment(EnvType.CLIENT)
public final class PlatformRuntimeModelRenderer {
    private static final int PASS_OPAQUE = 0;
    private static final int PASS_TRANSLUCENT = 1;
    private static final int PASS_EMISSIVE = 2;
    private static final ResourceLocation PORT_INDICATOR_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");

    private final float[] animPosScratch = new float[3];
    private final float[] animRotScratch = new float[3];
    private final Vector3f posScratch = new Vector3f();
    private final Vector3f normalScratch = new Vector3f();

    public void renderRuntimeModel(
            PlatformRuntimeModel model,
            double seconds,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int light,
            @Nullable Predicate<String> animateBonePredicate
    ) {
        float duration = model.duration();
        float animTime = 0.0F;
        if (duration > 0.0F) {
            animTime = (float) (seconds % (double) duration);
            if (animTime < 0.0F) {
                animTime += duration;
            }
        }

        int[] roots = model.rootBoneIndices();

        VertexConsumer opaqueConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(model.texture()));
        for (int i = 0; i < roots.length; i++) {
            this.renderBoneTree(model, roots[i], animTime, duration, poseStack, opaqueConsumer, light, OverlayTexture.NO_OVERLAY, PASS_OPAQUE, animateBonePredicate);
        }

        if (model.hasTranslucentQuads()) {
            VertexConsumer translucentConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(model.texture()));
            for (int i = 0; i < roots.length; i++) {
                this.renderBoneTree(model, roots[i], animTime, duration, poseStack, translucentConsumer, light, OverlayTexture.NO_OVERLAY, PASS_TRANSLUCENT, animateBonePredicate);
            }
        }

        if (model.hasEmissiveQuads()) {
            VertexConsumer emissiveConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(model.texture()));
            for (int i = 0; i < roots.length; i++) {
                this.renderBoneTree(model, roots[i], animTime, duration, poseStack, emissiveConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, PASS_EMISSIVE, animateBonePredicate);
            }
        }
    }

    public void renderPerimeterIoPorts(
            List<PlatformBlueprint.IoPort> ioPorts,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        if (ioPorts.isEmpty()) {
            return;
        }
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(PORT_INDICATOR_TEXTURE));
        PoseStack.Pose pose = poseStack.last();

        for (int i = 0; i < ioPorts.size(); i++) {
            PlatformBlueprint.IoPort port = ioPorts.get(i);
            PlatformIoPortType portType = port.portType();
            BlockPos local = port.localPos();
            float cx = local.getX();
            float cy = local.getY();
            float cz = local.getZ();

            if (port.localOutwardFacing() == Direction.SOUTH) {
                float faceZ = cz + 0.504F;
                this.emitColoredQuad(pose, consumer,
                        cx - 0.34F, cy + 0.06F, faceZ,
                        cx + 0.34F, cy + 0.06F, faceZ,
                        cx + 0.34F, cy + 0.36F, faceZ,
                        cx - 0.34F, cy + 0.36F, faceZ,
                        0.0F, 0.0F, 1.0F, 36, 40, 48, 255, LightTexture.FULL_BRIGHT);
                float ledZ = cz + 0.508F;
                this.emitColoredQuad(pose, consumer,
                        cx - 0.26F, cy + 0.11F, ledZ,
                        cx + 0.26F, cy + 0.11F, ledZ,
                        cx + 0.26F, cy + 0.31F, ledZ,
                        cx - 0.26F, cy + 0.31F, ledZ,
                        0.0F, 0.0F, 1.0F, portType.red(), portType.green(), portType.blue(), 255, LightTexture.FULL_BRIGHT);
            } else if (port.localOutwardFacing() == Direction.EAST) {
                float faceX = cx + 0.504F;
                this.emitColoredQuad(pose, consumer,
                        faceX, cy + 0.06F, cz + 0.34F,
                        faceX, cy + 0.06F, cz - 0.34F,
                        faceX, cy + 0.36F, cz - 0.34F,
                        faceX, cy + 0.36F, cz + 0.34F,
                        1.0F, 0.0F, 0.0F, 36, 40, 48, 255, LightTexture.FULL_BRIGHT);
                float ledX = cx + 0.508F;
                this.emitColoredQuad(pose, consumer,
                        ledX, cy + 0.11F, cz + 0.26F,
                        ledX, cy + 0.11F, cz - 0.26F,
                        ledX, cy + 0.31F, cz - 0.26F,
                        ledX, cy + 0.31F, cz + 0.26F,
                        1.0F, 0.0F, 0.0F, portType.red(), portType.green(), portType.blue(), 255, LightTexture.FULL_BRIGHT);
            }
        }
    }

    public static float facingToYRotDegrees(@Nullable Direction facing) {
        if (facing == null) {
            return 0.0F;
        }
        return switch (facing) {
            case EAST -> -90.0F;
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
    }

    private void renderBoneTree(
            PlatformRuntimeModel model,
            int boneIndex,
            float animTime,
            float duration,
            PoseStack poseStack,
            VertexConsumer consumer,
            int light,
            int overlay,
            int pass,
            @Nullable Predicate<String> animateBonePredicate
    ) {
        PlatformRuntimeModel.Bone bone = model.bones()[boneIndex];
        int[] children = model.childIndices(boneIndex);
        boolean animate = animateBonePredicate == null || animateBonePredicate.test(bone.name);

        boolean needsTransform = bone.hasOriginOffset || bone.hasRestRotation || (animate && (bone.hasAnimPos || bone.hasAnimRot));
        if (needsTransform) {
            poseStack.pushPose();

            float tx = bone.originX;
            float ty = bone.originY;
            float tz = bone.originZ;
            if (animate && bone.hasAnimPos) {
                bone.samplePosition(animTime, duration, this.animPosScratch);
                tx += this.animPosScratch[0];
                ty += this.animPosScratch[1];
                tz += this.animPosScratch[2];
            }
            if (tx != 0.0F || ty != 0.0F || tz != 0.0F) {
                poseStack.translate(tx, ty, tz);
            }

            float rx = bone.rotX;
            float ry = bone.rotY;
            float rz = bone.rotZ;
            if (animate && bone.hasAnimRot) {
                bone.sampleRotation(animTime, duration, this.animRotScratch);
                rx += this.animRotScratch[0];
                ry += this.animRotScratch[1];
                rz += this.animRotScratch[2];
            }
            if (rz != 0.0F) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(rz));
            }
            if (ry != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(ry));
            }
            if (rx != 0.0F) {
                poseStack.mulPose(Axis.XP.rotationDegrees(rx));
            }
        }

        float[] quads = switch (pass) {
            case PASS_TRANSLUCENT -> bone.translucentQuads;
            case PASS_EMISSIVE -> bone.emissiveQuads;
            default -> bone.opaqueQuads;
        };
        if (quads.length > 0) {
            this.emitQuads(quads, poseStack.last(), consumer, light, overlay);
        }

        for (int i = 0; i < children.length; i++) {
            this.renderBoneTree(model, children[i], animTime, duration, poseStack, consumer, light, overlay, pass, animateBonePredicate);
        }

        if (needsTransform) {
            poseStack.popPose();
        }
    }

    private void emitQuads(
            float[] quads,
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int light,
            int overlay
    ) {
        int len = quads.length;
        Matrix4f mat = pose.pose();
        Vector3f pos = this.posScratch;
        Vector3f norm = this.normalScratch;

        for (int i = 0; i < len; i += PlatformRuntimeModel.FLOATS_PER_QUAD) {
            pose.transformNormal(quads[i + 20], quads[i + 21], quads[i + 22], norm);
            float nx = norm.x;
            float ny = norm.y;
            float nz = norm.z;

            mat.transformPosition(quads[i], quads[i + 1], quads[i + 2], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(quads[i + 3], quads[i + 4])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 5], quads[i + 6], quads[i + 7], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(quads[i + 8], quads[i + 9])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 10], quads[i + 11], quads[i + 12], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(quads[i + 13], quads[i + 14])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 15], quads[i + 16], quads[i + 17], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(255, 255, 255, 255)
                    .setUv(quads[i + 18], quads[i + 19])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);
        }
    }

    private void emitColoredQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int r, int g, int b, int a,
            int light
    ) {
        Matrix4f mat = pose.pose();
        Vector3f pos = this.posScratch;
        Vector3f norm = this.normalScratch;
        pose.transformNormal(nx, ny, nz, norm);

        mat.transformPosition(x0, y0, z0, pos);
        consumer.addVertex(pos.x, pos.y, pos.z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm.x, norm.y, norm.z);

        mat.transformPosition(x1, y1, z1, pos);
        consumer.addVertex(pos.x, pos.y, pos.z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm.x, norm.y, norm.z);

        mat.transformPosition(x2, y2, z2, pos);
        consumer.addVertex(pos.x, pos.y, pos.z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm.x, norm.y, norm.z);

        mat.transformPosition(x3, y3, z3, pos);
        consumer.addVertex(pos.x, pos.y, pos.z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm.x, norm.y, norm.z);
    }
}
