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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.api.platform.PlatformIoPortType;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.api.platform.PlatformUpgradeFamily;
import dev.galacticraft.api.platform.PlatformUpgradeTier;
import dev.galacticraft.mod.client.render.platform.PlatformModelLoader;
import dev.galacticraft.mod.client.render.platform.PlatformRuntimeModel;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformBlueprint;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeAnchorRegistry;
import dev.galacticraft.mod.content.block.platform.PlatformUpgradeSlotState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * Renders the full animated 3D platform structure, fullbright emissive layer, color-coded lateral
 * perimeter I/O port indicators, and dynamic adaptive wing upgrades when a
 * {@link HangarTerminalBlockEntity} is formed.
 *
 * <p>Uses standard Minecraft {@link RenderType} buffers with primitive-only {@link VertexConsumer}
 * calls and pre-allocated scratch vectors for zero per-frame allocations and full Sodium / Iris /
 * ImmediatelyFast compatibility.
 */
@Environment(EnvType.CLIENT)
public class HangarTerminalBlockEntityRenderer implements BlockEntityRenderer<HangarTerminalBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final int PASS_OPAQUE = 0;
    private static final int PASS_TRANSLUCENT = 1;
    private static final int PASS_EMISSIVE = 2;
    private static final ResourceLocation PORT_INDICATOR_TEXTURE = ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");

    // Pre-allocated render-thread scratch buffers for zero-allocation vertex submission and FK sampling.
    private final float[] animPosScratch = new float[3];
    private final float[] animRotScratch = new float[3];
    private final Vector3f posScratch = new Vector3f();
    private final Vector3f normalScratch = new Vector3f();
    private float elevatorCabDeltaYOverride = Float.NaN;

    public HangarTerminalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(HangarTerminalBlockEntity blockEntity) {
        return blockEntity.isFormed();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void render(
            HangarTerminalBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer.renderBlockEntityAnimatedParts(
                blockEntity, partialTick, poseStack, bufferSource, packedLight
        );
        if (!blockEntity.isFormed()) {
            return;
        }

        PlatformType type = blockEntity.getPlatformType();
        PlatformSize size = blockEntity.getPlatformSize();
        if (type == null || size == null) {
            return;
        }

        String modelKey = size.modelKey(type);
        PlatformRuntimeModel model = PlatformModelLoader.INSTANCE.getModel(modelKey);
        if (model == null) {
            return;
        }

        Level level = blockEntity.getLevel();
        BlockPos terminalPos = blockEntity.getBlockPos();
        BlockPos padCenter = blockEntity.getPadCenterPos();
        if (padCenter == null) {
            padCenter = terminalPos;
        }

        int light = level != null
                ? LevelRenderer.getLightColor(level, padCenter.above())
                : packedLight;

        double seconds = level != null
                ? ((double) level.getGameTime() + (double) partialTick) / 20.0
                : 0.0;

        int offsetX = padCenter.getX() - terminalPos.getX();
        int offsetY = padCenter.getY() - terminalPos.getY();
        int offsetZ = padCenter.getZ() - terminalPos.getZ();

        PlatformCollisionRegistry.ElevatorTrack elevatorTrack = PlatformCollisionRegistry.getElevatorTrack(type, size);
        if (elevatorTrack != null) {
            double floorTopY = blockEntity.getInterpolatedElevatorFloorTopY(partialTick);
            this.elevatorCabDeltaYOverride = (float) (floorTopY - elevatorTrack.originY() - PlatformCollisionRegistry.ELEVATOR_DECK_TOP_OFFSET);
        } else {
            this.elevatorCabDeltaYOverride = Float.NaN;
        }

        poseStack.pushPose();
        poseStack.translate(offsetX + 0.5F, offsetY, offsetZ + 0.5F);

        float yRotDeg = facingToYRotDegrees(blockEntity.getFacing());
        if (yRotDeg != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotDeg));
        }

        this.renderRuntimeModel(model, seconds, poseStack, bufferSource, light, 255, 255, 255, 255, false);
        this.elevatorCabDeltaYOverride = Float.NaN;

        PlatformBlueprint blueprint = blockEntity.getActiveBlueprint();
        this.renderPerimeterIoPorts(blueprint.ioPorts(), poseStack, bufferSource);
        this.renderIntegratedUpgrades(blockEntity, modelKey, level, padCenter, seconds, partialTick, poseStack, bufferSource, light);

        poseStack.popPose();
    }

    private void renderRuntimeModel(
            PlatformRuntimeModel model,
            double seconds,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int light,
            int r,
            int g,
            int b,
            int a,
            boolean forceTranslucent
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

        // Pass 1: Opaque geometry (or translucent hologram tint while under construction).
        RenderType baseType = forceTranslucent
                ? RenderType.entityTranslucent(model.texture())
                : RenderType.entityCutoutNoCull(model.texture());
        VertexConsumer opaqueConsumer = bufferSource.getBuffer(baseType);
        for (int i = 0; i < roots.length; i++) {
            this.renderBoneTree(model, roots[i], animTime, duration, poseStack, opaqueConsumer, light, OverlayTexture.NO_OVERLAY, PASS_OPAQUE, r, g, b, a);
        }

        // Pass 2: Translucent geometry submitted consecutively after opaque pass completes.
        if (model.hasTranslucentQuads()) {
            VertexConsumer translucentConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(model.texture()));
            for (int i = 0; i < roots.length; i++) {
                this.renderBoneTree(model, roots[i], animTime, duration, poseStack, translucentConsumer, light, OverlayTexture.NO_OVERLAY, PASS_TRANSLUCENT, r, g, b, a);
            }
        }

        // Pass 3: Fullbright emissive layer (Sodium 0.6 / Iris safe via LightTexture.FULL_BRIGHT).
        if (model.hasEmissiveQuads()) {
            VertexConsumer emissiveConsumer = bufferSource.getBuffer(
                    forceTranslucent ? RenderType.entityTranslucent(model.texture()) : RenderType.entityCutoutNoCull(model.texture())
            );
            for (int i = 0; i < roots.length; i++) {
                this.renderBoneTree(model, roots[i], animTime, duration, poseStack, emissiveConsumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, PASS_EMISSIVE, r, g, b, a);
            }
        }
    }

    private void renderPerimeterIoPorts(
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

            // Subtle dark bezel + bright color-coded lateral I/O port indicator on the outward deck face
            if (port.localOutwardFacing() == Direction.SOUTH) {
                float faceZ = cz + 0.504F;
                this.emitColoredQuad(pose, consumer,
                        cx - 0.34F, cy + 0.08F, faceZ,
                        cx + 0.34F, cy + 0.08F, faceZ,
                        cx + 0.34F, cy + 0.42F, faceZ,
                        cx - 0.34F, cy + 0.42F, faceZ,
                        0.0F, 0.0F, 1.0F, 36, 40, 48, 255, LightTexture.FULL_BRIGHT);
                float ledZ = cz + 0.508F;
                this.emitColoredQuad(pose, consumer,
                        cx - 0.26F, cy + 0.14F, ledZ,
                        cx + 0.26F, cy + 0.14F, ledZ,
                        cx + 0.26F, cy + 0.36F, ledZ,
                        cx - 0.26F, cy + 0.36F, ledZ,
                        0.0F, 0.0F, 1.0F, portType.red(), portType.green(), portType.blue(), 255, LightTexture.FULL_BRIGHT);
            } else if (port.localOutwardFacing() == Direction.EAST) {
                float faceX = cx + 0.504F;
                this.emitColoredQuad(pose, consumer,
                        faceX, cy + 0.08F, cz + 0.34F,
                        faceX, cy + 0.08F, cz - 0.34F,
                        faceX, cy + 0.42F, cz - 0.34F,
                        faceX, cy + 0.42F, cz + 0.34F,
                        1.0F, 0.0F, 0.0F, 36, 40, 48, 255, LightTexture.FULL_BRIGHT);
                float ledX = cx + 0.508F;
                this.emitColoredQuad(pose, consumer,
                        ledX, cy + 0.14F, cz + 0.26F,
                        ledX, cy + 0.14F, cz - 0.26F,
                        ledX, cy + 0.36F, cz - 0.26F,
                        ledX, cy + 0.36F, cz + 0.26F,
                        1.0F, 0.0F, 0.0F, portType.red(), portType.green(), portType.blue(), 255, LightTexture.FULL_BRIGHT);
            }
        }
    }

    private void renderIntegratedUpgrades(
            HangarTerminalBlockEntity blockEntity,
            String platformModelKey,
            Level level,
            BlockPos padCenter,
            double seconds,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int fallbackLight
    ) {
        int count = blockEntity.getUpgradeSlotCount();
        if (count <= 0) {
            return;
        }

        Direction facing = blockEntity.getFacing();

        for (int i = 0; i < count; i++) {
            PlatformUpgradeSlotState slot = blockEntity.getUpgradeSlot(i);
            if (slot == null || slot.isEmpty()) {
                continue;
            }
            PlatformUpgradeFamily family = slot.family();
            PlatformUpgradeTier tier = slot.tier();
            if (family == null || tier == null) {
                continue;
            }

            PlatformUpgradeAnchorRegistry.UpgradeAnchor anchor = PlatformUpgradeAnchorRegistry.get(platformModelKey, family);
            if (anchor == null) {
                continue;
            }

            PlatformRuntimeModel upgradeModel = PlatformModelLoader.INSTANCE.getModel(anchor.resolveModelKey(family, tier));
            if (upgradeModel == null) {
                continue;
            }

            int anchorLight = fallbackLight;
            if (level != null) {
                BlockPos localBlock = new BlockPos(
                        Mth.floor(anchor.xBlocks()),
                        Math.max(1, Mth.ceil(anchor.yBlocks() + 0.5F)),
                        Mth.floor(anchor.zBlocks())
                );
                BlockPos worldAnchor = PlatformBlueprint.toWorldPos(padCenter, facing, localBlock);
                anchorLight = LevelRenderer.getLightColor(level, worldAnchor);
            }

            poseStack.pushPose();
            poseStack.translate(anchor.xBlocks(), anchor.yBlocks(), anchor.zBlocks());
            if (anchor.yawDeg() != 0.0F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(anchor.yawDeg()));
            }
            float s = anchor.scale();

            if (slot.isOperational()) {
                if (s != 1.0F) {
                    poseStack.scale(s, s, s);
                }
                this.renderRuntimeModel(upgradeModel, seconds, poseStack, bufferSource, anchorLight, 255, 255, 255, 255, false);
            } else {
                float total = Math.max(1.0F, (float) slot.workTotalTicks());
                float rawFraction = Mth.clamp(((float) slot.workProgressTicks() + partialTick) / total, 0.0F, 1.0F);
                boolean removing = slot.workState() == PlatformUpgradeSlotState.WorkState.REMOVING;
                float buildHeight = removing ? Math.max(0.08F, 1.0F - rawFraction) : Math.max(0.08F, rawFraction);

                poseStack.pushPose();
                poseStack.scale(s, s * buildHeight, s);
                int tintR = removing ? 255 : 120;
                int tintG = removing ? 185 : 230;
                int tintB = removing ? 75 : 255;
                this.renderRuntimeModel(upgradeModel, seconds * 0.35, poseStack, bufferSource, anchorLight, tintR, tintG, tintB, 195, true);
                poseStack.popPose();

                if (!anchor.structuralOverlay()) {
                    this.renderWorkProgressBar(poseStack, bufferSource, rawFraction, removing);
                }
            }

            poseStack.popPose();
        }
    }

    private void renderWorkProgressBar(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float progress,
            boolean removing
    ) {
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(PORT_INDICATOR_TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        float halfW = 0.42F;
        float fillRight = -halfW + (halfW * 2.0F * Mth.clamp(progress, 0.02F, 1.0F));
        float barBottom = 0.06F;
        float barTop = 0.16F;
        int r = removing ? 255 : 56;
        int g = removing ? 165 : 217;
        int b = removing ? 48 : 245;

        // Render on both Z sides of the socket collar so it is readable from any angle
        this.emitColoredQuad(pose, consumer,
                -halfW, barBottom, 0.51F,
                fillRight, barBottom, 0.51F,
                fillRight, barTop, 0.51F,
                -halfW, barTop, 0.51F,
                0.0F, 0.0F, 1.0F, r, g, b, 255, LightTexture.FULL_BRIGHT);
        this.emitColoredQuad(pose, consumer,
                fillRight, barBottom, -0.51F,
                -halfW, barBottom, -0.51F,
                -halfW, barTop, -0.51F,
                fillRight, barTop, -0.51F,
                0.0F, 0.0F, -1.0F, r, g, b, 255, LightTexture.FULL_BRIGHT);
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
            int r,
            int g,
            int b,
            int a
    ) {
        PlatformRuntimeModel.Bone bone = model.bones()[boneIndex];
        int[] children = model.childIndices(boneIndex);

        boolean isInteractiveElevator = "elevator_cab".equals(bone.name) && !Float.isNaN(this.elevatorCabDeltaYOverride);
        boolean needsTransform = bone.hasOriginOffset || bone.hasRestRotation || bone.hasAnimPos || bone.hasAnimRot || isInteractiveElevator;
        if (needsTransform) {
            poseStack.pushPose();

            float tx = bone.originX;
            float ty = bone.originY;
            float tz = bone.originZ;
            if (isInteractiveElevator) {
                ty += this.elevatorCabDeltaYOverride;
            } else if (bone.hasAnimPos) {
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
            if (bone.hasAnimRot) {
                bone.sampleRotation(animTime, duration, this.animRotScratch);
                rx += this.animRotScratch[0];
                ry += this.animRotScratch[1];
                rz += this.animRotScratch[2];
            }
            // Match Blockbench 5.0 ZYX Euler rotation order (Rz * Ry * Rx).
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
            this.emitQuads(quads, poseStack.last(), consumer, light, overlay, r, g, b, a);
        }

        for (int i = 0; i < children.length; i++) {
            this.renderBoneTree(model, children[i], animTime, duration, poseStack, consumer, light, overlay, pass, r, g, b, a);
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
            int overlay,
            int r,
            int g,
            int b,
            int a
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
                    .setColor(r, g, b, a)
                    .setUv(quads[i + 3], quads[i + 4])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 5], quads[i + 6], quads[i + 7], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(r, g, b, a)
                    .setUv(quads[i + 8], quads[i + 9])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 10], quads[i + 11], quads[i + 12], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(r, g, b, a)
                    .setUv(quads[i + 13], quads[i + 14])
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(nx, ny, nz);

            mat.transformPosition(quads[i + 15], quads[i + 16], quads[i + 17], pos);
            consumer.addVertex(pos.x, pos.y, pos.z)
                    .setColor(r, g, b, a)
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

    private static float adaptiveScaleForSize(PlatformSize size) {
        return switch (size) {
            case SIZE_1X1 -> 0.92F;
            case SIZE_3X3 -> 1.00F;
            case SIZE_5X5 -> 1.08F;
            case SIZE_7X7 -> 1.15F;
            case SIZE_9X9 -> 1.22F;
            case SIZE_11X11 -> 1.28F;
        };
    }

    /**
     * Converts terminal facing into the matching Y rotation angle in degrees, mirroring
     * {@link dev.galacticraft.mod.content.block.platform.PlatformBlueprint#toWorldPos(BlockPos, Direction, BlockPos)}.
     */
    private static float facingToYRotDegrees(Direction facing) {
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
}
