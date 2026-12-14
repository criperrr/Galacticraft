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
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.gravity.GravityFieldManager;
import dev.galacticraft.mod.gravity.GravityMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Sodium/Iris-safe holographic boundary preview for {@link GravityNormalizerBlockEntity}
 * rendered exclusively through {@link RenderType#lines()} with zero per-frame allocations.
 */
@Environment(EnvType.CLIENT)
public class GravityNormalizerRenderer implements BlockEntityRenderer<GravityNormalizerBlockEntity> {
    private static final int RING_SEGMENTS = 48;
    private static final float[] COS_TABLE = new float[RING_SEGMENTS + 1];
    private static final float[] SIN_TABLE = new float[RING_SEGMENTS + 1];

    static {
        for (int i = 0; i <= RING_SEGMENTS; i++) {
            float angle = (float) (i * (Math.PI * 2.0D) / RING_SEGMENTS);
            COS_TABLE[i] = Mth.cos(angle);
            SIN_TABLE[i] = Mth.sin(angle);
        }
    }

    public GravityNormalizerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GravityNormalizerBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer.renderBlockEntityAnimatedParts(
                be, partialTick, poseStack, bufferSource, packedLight
        );
        Level level = be.getLevel();
        if (level == null) {
            return;
        }
        BlockPos pos = be.getBlockPos();
        GravityFieldEntry entry = GravityFieldManager.getField(level, pos);
        if (entry == null || !entry.previewVisible()) {
            return;
        }

        float gNorm = Mth.clamp((entry.targetGravity() - 0.16F) / 1.84F, 0.0F, 1.0F);
        float r = Mth.lerp(gNorm, 0.22F, 1.00F);
        float g = Mth.lerp(gNorm, 0.88F, 0.65F);
        float b = Mth.lerp(gNorm, 1.00F, 0.22F);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        PoseStack.Pose pose = poseStack.last();

        if (entry.mode() == GravityMode.APPROXIMATE_RADIUS) {
            float radius = entry.activeRadius();
            drawRing(pose, consumer, 0.5F, 0.5F, 0.5F, radius, 0, r, g, b, 0.85F);
            drawRing(pose, consumer, 0.5F, 0.5F, 0.5F, radius, 1, r, g, b, 0.65F);
            drawRing(pose, consumer, 0.5F, 0.5F, 0.5F, radius, 2, r, g, b, 0.65F);

            float innerRadius = radius - GravityFieldEntry.EDGE_FALLOFF;
            if (innerRadius > 1.0F) {
                drawRing(pose, consumer, 0.5F, 0.5F, 0.5F, innerRadius, 0, r, g, b, 0.35F);
            }
        } else {
            double minX = entry.minX() - pos.getX();
            double minY = entry.minY() - pos.getY();
            double minZ = entry.minZ() - pos.getZ();
            double maxX = entry.maxX() + 1.0D - pos.getX();
            double maxY = entry.maxY() + 1.0D - pos.getY();
            double maxZ = entry.maxZ() + 1.0D - pos.getZ();
            LevelRenderer.renderLineBox(poseStack, consumer, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, 0.85F);
        }
    }

    private static void drawRing(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float cx,
            float cy,
            float cz,
            float radius,
            int plane,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float c0 = COS_TABLE[i] * radius;
            float s0 = SIN_TABLE[i] * radius;
            float c1 = COS_TABLE[i + 1] * radius;
            float s1 = SIN_TABLE[i + 1] * radius;

            float x0, y0, z0, x1, y1, z1;
            if (plane == 0) { // XZ horizontal ring
                x0 = cx + c0;
                y0 = cy;
                z0 = cz + s0;
                x1 = cx + c1;
                y1 = cy;
                z1 = cz + s1;
            } else if (plane == 1) { // XY vertical ring
                x0 = cx + c0;
                y0 = cy + s0;
                z0 = cz;
                x1 = cx + c1;
                y1 = cy + s1;
                z1 = cz;
            } else { // YZ vertical ring
                x0 = cx;
                y0 = cy + s0;
                z0 = cz + c0;
                x1 = cx;
                y1 = cy + s1;
                z1 = cz + c1;
            }

            float nx = x1 - x0;
            float ny = y1 - y0;
            float nz = z1 - z0;
            float invLen = Mth.invSqrt(nx * nx + ny * ny + nz * nz + 1.0E-6F);
            nx *= invLen;
            ny *= invLen;
            nz *= invLen;

            consumer.addVertex(pose, x0, y0, z0).setColor(red, green, blue, alpha).setNormal(pose, nx, ny, nz);
            consumer.addVertex(pose, x1, y1, z1).setColor(red, green, blue, alpha).setNormal(pose, nx, ny, nz);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(GravityNormalizerBlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            return false;
        }
        GravityFieldEntry entry = GravityFieldManager.getField(level, blockEntity.getBlockPos());
        return entry != null && entry.previewVisible();
    }

    @Override
    public int getViewDistance() {
        return 64;
    }
}
