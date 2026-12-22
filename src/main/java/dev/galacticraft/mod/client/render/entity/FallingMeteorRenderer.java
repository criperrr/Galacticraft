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

package dev.galacticraft.mod.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.environment.FallenMeteorBlock;
import dev.galacticraft.mod.content.entity.FallingMeteorEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static dev.galacticraft.mod.content.GCBlocks.FALLEN_METEOR;

@Environment(EnvType.CLIENT)
public class FallingMeteorRenderer extends EntityRenderer<FallingMeteorEntity> {
    private static final ResourceLocation TEXTURE = Constant.id("textures/block/fallen_meteor.png");
    private static final BlockState METEOR_BLOCK_STATE = FALLEN_METEOR.defaultBlockState().setValue(FallenMeteorBlock.HEAT, 5);

    private final BlockRenderDispatcher dispatcher;

    public FallingMeteorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 1.0f;
        this.dispatcher = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(FallingMeteorEntity entity, float yaw, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light) {
        int size = Mth.clamp(entity.getSize(), 1, 7);
        float scale = 0.68F + (size - 1) * 0.42F; // 0.68 (micrometeorite) -> 3.20 (colossal impactor)
        float yRot = Mth.lerp(tickDelta, entity.yRotO, entity.getYRot());
        float xRot = Mth.lerp(tickDelta, entity.xRotO, entity.getXRot());

        matrices.pushPose();
        matrices.mulPose(Axis.YP.rotationDegrees(yRot));
        matrices.mulPose(Axis.XP.rotationDegrees(xRot));
        matrices.scale(scale, scale, scale);
        matrices.translate(-0.5, -0.5, -0.5);

        this.dispatcher.renderSingleBlock(
                METEOR_BLOCK_STATE,
                matrices,
                vertexConsumers,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY
        );

        matrices.popPose();

        // Incandescent atmospheric/vacuum plasma reentry cone rendered via MultiBufferSource outside tumble rotations
        matrices.pushPose();
        renderReentryPlasmaCone(entity, matrices, vertexConsumers, scale);
        matrices.popPose();
    }

    private static void renderReentryPlasmaCone(
            FallingMeteorEntity entity,
            PoseStack matrices,
            MultiBufferSource consumers,
            float scale
    ) {
        Vec3 vel = entity.getDeltaMovement();
        double lenSq = vel.lengthSqr();
        double tx;
        double ty;
        double tz;
        if (lenSq < 1.0E-4D) {
            tx = 0.0D;
            ty = 1.0D;
            tz = 0.0D;
        } else {
            double invLen = 1.0D / Math.sqrt(lenSq);
            tx = -vel.x * invLen;
            ty = -vel.y * invLen;
            tz = -vel.z * invLen;
        }

        // Orthonormal basis perpendicular to tail vector
        double ux = Math.abs(ty) < 0.92D ? -tz : 1.0D;
        double uy = 0.0D;
        double uz = Math.abs(ty) < 0.92D ? tx : 0.0D;
        double uLen = Math.sqrt(ux * ux + uz * uz);
        if (uLen > 1.0E-5D) {
            ux /= uLen;
            uz /= uLen;
        }
        double vx = ty * uz - tz * uy;
        double vy = tz * ux - tx * uz;
        double vz = tx * uy - ty * ux;

        float baseR = 0.68F * scale;
        float tailLen = (3.4F + entity.getSize() * 0.65F) * scale;
        float tipX = (float) (tx * tailLen);
        float tipY = (float) (ty * tailLen);
        float tipZ = (float) (tz * tailLen);

        Matrix4f mat = matrices.last().pose();
        VertexConsumer buf = consumers.getBuffer(RenderType.lightning());
        int segs = 8;
        for (int i = 0; i < segs; i++) {
            double a0 = (i * Math.PI * 2.0D) / segs;
            double a1 = ((i + 1) * Math.PI * 2.0D) / segs;
            float c0 = (float) Math.cos(a0);
            float s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1);
            float s1 = (float) Math.sin(a1);

            float bx0 = (float) ((ux * c0 + vx * s0) * baseR);
            float by0 = (float) ((uy * c0 + vy * s0) * baseR);
            float bz0 = (float) ((uz * c0 + vz * s0) * baseR);
            float bx1 = (float) ((ux * c1 + vx * s1) * baseR);
            float by1 = (float) ((uy * c1 + vy * s1) * baseR);
            float bz1 = (float) ((uz * c1 + vz * s1) * baseR);

            // Outer fiery orange plasma sheath
            buf.addVertex(mat, bx0, by0, bz0).setColor(1.0F, 0.56F, 0.14F, 0.52F);
            buf.addVertex(mat, bx1, by1, bz1).setColor(1.0F, 0.56F, 0.14F, 0.52F);
            buf.addVertex(mat, tipX, tipY, tipZ).setColor(1.0F, 0.25F, 0.05F, 0.0F);
            buf.addVertex(mat, tipX, tipY, tipZ).setColor(1.0F, 0.25F, 0.05F, 0.0F);

            // Bright white-gold core
            buf.addVertex(mat, bx0 * 0.45F, by0 * 0.45F, bz0 * 0.45F).setColor(1.0F, 0.95F, 0.72F, 0.78F);
            buf.addVertex(mat, bx1 * 0.45F, by1 * 0.45F, bz1 * 0.45F).setColor(1.0F, 0.95F, 0.72F, 0.78F);
            buf.addVertex(mat, tipX * 0.55F, tipY * 0.55F, tipZ * 0.55F).setColor(1.0F, 0.72F, 0.25F, 0.0F);
            buf.addVertex(mat, tipX * 0.55F, tipY * 0.55F, tipZ * 0.55F).setColor(1.0F, 0.72F, 0.25F, 0.0F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FallingMeteorEntity entity) {
        return TEXTURE;
    }
}
