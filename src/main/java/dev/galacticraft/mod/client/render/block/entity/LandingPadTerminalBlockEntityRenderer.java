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
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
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

/**
 * Renders the unified Surviving-Mars-inspired multiblock surface overlay (octagonal steel frame,
 * diagonal blast-deflector exhaust grates, white/orange bullseye rings, central aerospace 'H' pad
 * emblem, cardinal approach chevrons) and 4 animated full-bright 3D corner beacon bollards when a
 * {@link LandingPadTerminalBlockEntity} is formed.
 */
@Environment(EnvType.CLIENT)
public class LandingPadTerminalBlockEntityRenderer implements BlockEntityRenderer<LandingPadTerminalBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final ResourceLocation SURFACE_OVERLAY_TEXTURE = Constant.id("textures/entity/landing_pad/landing_pad_surface_overlay.png");
    private static final ResourceLocation BEACON_TEXTURE = Constant.id("textures/entity/landing_pad/landing_pad_beacon.png");
    private static final ResourceLocation HOUSING_TEXTURE = Constant.id("textures/block/landing_pad_side.png");

    private static final float OVERLAY_Y = 7.08F / 16.0F;
    private static final float CURB_INSET = 3.05F / 16.0F;
    private static final float PEDESTAL_TOP_Y = 10.0F / 16.0F;

    private final Vector3f posScratch = new Vector3f();
    private final Vector3f normScratch = new Vector3f();

    public LandingPadTerminalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(LandingPadTerminalBlockEntity blockEntity) {
        return blockEntity.isPadFormed();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void render(
            LandingPadTerminalBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer.renderBlockEntityAnimatedParts(
                blockEntity, partialTick, poseStack, bufferSource, packedLight
        );
        if (!blockEntity.isPadFormed()) {
            return;
        }

        Level level = blockEntity.getLevel();
        BlockPos terminalPos = blockEntity.getBlockPos();
        BlockPos padCenter = blockEntity.getPadCenterPos();
        int widthX = Math.max(3, blockEntity.getDeckWidthX());
        int depthZ = Math.max(3, blockEntity.getDeckDepthZ());

        int light = level != null
                ? LevelRenderer.getLightColor(level, padCenter.above())
                : packedLight;

        float offsetX = (padCenter.getX() - terminalPos.getX()) + ((widthX & 1) == 0 ? 1.0F : 0.5F);
        float offsetY = padCenter.getY() - terminalPos.getY();
        float offsetZ = (padCenter.getZ() - terminalPos.getZ()) + ((depthZ & 1) == 0 ? 1.0F : 0.5F);

        float halfW = (widthX * 0.5F) - CURB_INSET;
        float halfD = (depthZ * 0.5F) - CURB_INSET;

        // 1. Unified Surviving Mars multiblock surface markings stretched cleanly across the formed deck
        poseStack.pushPose();
        poseStack.translate(offsetX, offsetY, offsetZ);
        float yRotDeg = facingToYRotDegrees(blockEntity.getPadFacing());
        if (yRotDeg != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotDeg));
        }

        float drawHalfW = (yRotDeg == 90.0F || yRotDeg == 270.0F) ? halfD : halfW;
        float drawHalfD = (yRotDeg == 90.0F || yRotDeg == 270.0F) ? halfW : halfD;

        VertexConsumer overlayConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(SURFACE_OVERLAY_TEXTURE));
        this.emitTopQuad(
                poseStack.last(),
                overlayConsumer,
                -drawHalfW, OVERLAY_Y, -drawHalfD,
                drawHalfW, OVERLAY_Y, drawHalfD,
                255, 255, 255, 255,
                light
        );
        poseStack.popPose();

        // 2. Four 3D corner beacon bollards seated on the raised corner pedestals
        float beaconHalfX = (widthX * 0.5F) - (2.0F / 16.0F);
        float beaconHalfZ = (depthZ * 0.5F) - (2.0F / 16.0F);

        double timeTicks = level != null ? ((double) level.getGameTime() + partialTick) : 0.0;
        boolean launching = blockEntity.isLaunchSequenceActive();
        boolean docked = blockEntity.isRocketDocked();

        poseStack.pushPose();
        poseStack.translate(offsetX, offsetY, offsetZ);

        // Pass 2A: Dark industrial bollard bases and protective caps
        VertexConsumer housingConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(HOUSING_TEXTURE));
        for (int c = 0; c < 4; c++) {
            float bx = (c == 0 || c == 3) ? -beaconHalfX : beaconHalfX;
            float bz = (c == 0 || c == 1) ? -beaconHalfZ : beaconHalfZ;
            this.emitBox(poseStack.last(), housingConsumer,
                    bx - 0.105F, PEDESTAL_TOP_Y, bz - 0.105F,
                    bx + 0.105F, PEDESTAL_TOP_Y + 0.115F, bz + 0.105F,
                    185, 192, 204, 255, light);
            this.emitBox(poseStack.last(), housingConsumer,
                    bx - 0.095F, PEDESTAL_TOP_Y + 0.255F, bz - 0.095F,
                    bx + 0.095F, PEDESTAL_TOP_Y + 0.295F, bz + 0.095F,
                    165, 174, 188, 255, light);
        }

        // Pass 2B: Emissive full-bright beacon lenses (state-reactive lighting)
        VertexConsumer beaconConsumer = bufferSource.getBuffer(RenderType.entityTranslucent(BEACON_TEXTURE));
        int activeCorner = ((int) Math.floor(timeTicks / 3.0)) & 3;
        float readyPulse = 0.70F + 0.30F * Mth.sin((float) (timeTicks * 0.12));

        for (int c = 0; c < 4; c++) {
            float bx = (c == 0 || c == 3) ? -beaconHalfX : beaconHalfX;
            float bz = (c == 0 || c == 1) ? -beaconHalfZ : beaconHalfZ;
            int r;
            int g;
            int b;
            if (launching) {
                if (c == activeCorner) {
                    r = 255;
                    g = 176;
                    b = 52;
                } else {
                    r = 185;
                    g = 72;
                    b = 20;
                }
            } else if (docked) {
                r = 56;
                g = 224;
                b = 158;
            } else {
                r = Math.round(248 * readyPulse);
                g = Math.round(174 * readyPulse);
                b = Math.round(46 * readyPulse);
            }
            this.emitBox(poseStack.last(), beaconConsumer,
                    bx - 0.082F, PEDESTAL_TOP_Y + 0.115F, bz - 0.082F,
                    bx + 0.082F, PEDESTAL_TOP_Y + 0.255F, bz + 0.082F,
                    r, g, b, 245, LightTexture.FULL_BRIGHT);
        }

        poseStack.popPose();
    }

    private void emitTopQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float minX, float y, float minZ,
            float maxX, float y2, float maxZ,
            int r, int g, int b, int a,
            int light
    ) {
        this.emitQuad(pose, consumer,
                minX, y, minZ, 0.0F, 0.0F,
                minX, y2, maxZ, 0.0F, 1.0F,
                maxX, y2, maxZ, 1.0F, 1.0F,
                maxX, y, minZ, 1.0F, 0.0F,
                0.0F, 1.0F, 0.0F, r, g, b, a, light);
    }

    private void emitBox(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int r, int g, int b, int a,
            int light
    ) {
        // Top (+Y)
        this.emitQuad(pose, consumer,
                x0, y1, z0, 0, 0, x0, y1, z1, 0, 1, x1, y1, z1, 1, 1, x1, y1, z0, 1, 0,
                0, 1, 0, r, g, b, a, light);
        // North (-Z)
        this.emitQuad(pose, consumer,
                x1, y1, z0, 0, 0, x1, y0, z0, 0, 1, x0, y0, z0, 1, 1, x0, y1, z0, 1, 0,
                0, 0, -1, r, g, b, a, light);
        // South (+Z)
        this.emitQuad(pose, consumer,
                x0, y1, z1, 0, 0, x0, y0, z1, 0, 1, x1, y0, z1, 1, 1, x1, y1, z1, 1, 0,
                0, 0, 1, r, g, b, a, light);
        // West (-X)
        this.emitQuad(pose, consumer,
                x0, y1, z0, 0, 0, x0, y0, z0, 0, 1, x0, y0, z1, 1, 1, x0, y1, z1, 1, 0,
                -1, 0, 0, r, g, b, a, light);
        // East (+X)
        this.emitQuad(pose, consumer,
                x1, y1, z1, 0, 0, x1, y0, z1, 0, 1, x1, y0, z0, 1, 1, x1, y1, z0, 1, 0,
                1, 0, 0, r, g, b, a, light);
    }

    private void emitQuad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float nx, float ny, float nz,
            int r, int g, int b, int a,
            int light
    ) {
        Matrix4f mat = pose.pose();
        pose.transformNormal(nx, ny, nz, this.normScratch);
        float tnx = this.normScratch.x;
        float tny = this.normScratch.y;
        float tnz = this.normScratch.z;

        mat.transformPosition(x0, y0, z0, this.posScratch);
        consumer.addVertex(this.posScratch.x, this.posScratch.y, this.posScratch.z)
                .setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(tnx, tny, tnz);

        mat.transformPosition(x1, y1, z1, this.posScratch);
        consumer.addVertex(this.posScratch.x, this.posScratch.y, this.posScratch.z)
                .setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(tnx, tny, tnz);

        mat.transformPosition(x2, y2, z2, this.posScratch);
        consumer.addVertex(this.posScratch.x, this.posScratch.y, this.posScratch.z)
                .setColor(r, g, b, a).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(tnx, tny, tnz);

        mat.transformPosition(x3, y3, z3, this.posScratch);
        consumer.addVertex(this.posScratch.x, this.posScratch.y, this.posScratch.z)
                .setColor(r, g, b, a).setUv(u3, v3).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(tnx, tny, tnz);
    }

    private static float facingToYRotDegrees(Direction facing) {
        if (facing == null) {
            return 0.0F;
        }
        return switch (facing) {
            case SOUTH -> 0.0F;
            case WEST -> 90.0F;
            case NORTH -> 180.0F;
            case EAST -> 270.0F;
            default -> 0.0F;
        };
    }
}
