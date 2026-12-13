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
import dev.galacticraft.mod.client.model.GCRenderTypes;
import dev.galacticraft.mod.content.block.entity.machine.WaterTankBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Controller-only volumetric interior water renderer for {@link WaterTankBlockEntity} (up to 3x3x7).
 * Emits a single properly lit, textured translucent water prism in 1 draw pass
 * (Sodium 0.6 &amp; Iris safe, zero per-frame allocations).
 */
@Environment(EnvType.CLIENT)
public class WaterTankBlockEntityRenderer implements BlockEntityRenderer<WaterTankBlockEntity> {
    private static final ResourceLocation WATER_STILL_SPRITE = ResourceLocation.withDefaultNamespace("block/water_still");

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

        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL_SPRITE);
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        VertexConsumer vc = bufferSource.getBuffer(GCRenderTypes.entityTranslucentNoDepthWrite(InventoryMenu.BLOCK_ATLAS));

        // Crisp aerospace cyan-blue water body
        int r = 58;
        int g = 186;
        int b = 245;
        int a = 190;

        // Top meniscus (brighter specular highlight)
        quad(vc, mat, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0,
                u0, v0, u0, v1, u1, v1, u1, v0, 118, 224, 255, 224, packedLight, 0.0F, 1.0F, 0.0F);
        // Bottom
        quad(vc, mat, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1,
                u0, v1, u0, v0, u1, v0, u1, v1, (int) (r * 0.75F), (int) (g * 0.75F), (int) (b * 0.82F), a, packedLight, 0.0F, -1.0F, 0.0F);
        // North (-Z)
        quad(vc, mat, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0,
                u1, v1, u0, v1, u0, v0, u1, v0, (int) (r * 0.90F), (int) (g * 0.90F), (int) (b * 0.95F), a, packedLight, 0.0F, 0.0F, -1.0F);
        // South (+Z)
        quad(vc, mat, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1,
                u0, v1, u1, v1, u1, v0, u0, v0, (int) (r * 0.90F), (int) (g * 0.90F), (int) (b * 0.95F), a, packedLight, 0.0F, 0.0F, 1.0F);
        // West (-X)
        quad(vc, mat, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0,
                u0, v1, u1, v1, u1, v0, u0, v0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.90F), a, packedLight, -1.0F, 0.0F, 0.0F);
        // East (+X)
        quad(vc, mat, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1,
                u1, v1, u0, v1, u0, v0, u1, v0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.90F), a, packedLight, 1.0F, 0.0F, 0.0F);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose pose,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float u0, float v0, float u1, float v1, float u2, float v2, float u3, float v3,
                             int r, int g, int b, int a, int light,
                             float nx, float ny, float nz) {
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u2, v2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u3, v3).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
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
