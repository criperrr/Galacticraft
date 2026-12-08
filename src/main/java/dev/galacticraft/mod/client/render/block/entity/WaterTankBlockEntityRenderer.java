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
import dev.galacticraft.mod.content.block.entity.machine.WaterTankBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Controller-only volumetric interior water renderer for {@link WaterTankBlockEntity} (up to 3x3x7).
 * Emits a single translucent water prism spanning the entire formed multiblock in 1 draw pass
 * (Sodium 0.6 &amp; Iris safe, zero per-frame allocations).
 */
@Environment(EnvType.CLIENT)
public class WaterTankBlockEntityRenderer implements BlockEntityRenderer<WaterTankBlockEntity> {

    public WaterTankBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(@NotNull WaterTankBlockEntity be, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.isController()) {
            return;
        }
        float fill = be.getFillRatio();
        if (fill <= 0.002F) {
            return;
        }

        float x0 = 0.07F;
        float z0 = 0.07F;
        float x1 = be.getTankWidth() - 0.07F;
        float z1 = be.getTankDepth() - 0.07F;
        float y0 = 0.08F;
        float maxY = be.getTankHeight() - 0.08F;
        float y1 = y0 + (maxY - y0) * fill;

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.debugFilledBox());

        // Crisp aerospace cyan-blue water body
        float r = 0.16F;
        float g = 0.68F;
        float b = 0.94F;
        float a = 0.72F;

        // Top meniscus (brighter specular highlight)
        quad(vc, mat, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0.38F, 0.84F, 0.98F, 0.86F);
        // Bottom
        quad(vc, mat, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, r * 0.75F, g * 0.75F, b * 0.8F, a);
        // North (z0)
        quad(vc, mat, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.9F, g * 0.9F, b * 0.95F, a);
        // South (z1)
        quad(vc, mat, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r * 0.9F, g * 0.9F, b * 0.95F, a);
        // West (x0)
        quad(vc, mat, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.82F, g * 0.82F, b * 0.9F, a);
        // East (x1)
        quad(vc, mat, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.82F, g * 0.82F, b * 0.9F, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float r, float g, float b, float a) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull WaterTankBlockEntity be) {
        return be.isController() && (be.getTankWidth() > 1 || be.getTankDepth() > 1 || be.getTankHeight() > 1);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
