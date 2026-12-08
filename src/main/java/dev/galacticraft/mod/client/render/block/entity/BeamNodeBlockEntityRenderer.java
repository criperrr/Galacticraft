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
import dev.galacticraft.mod.content.block.entity.machine.BeamNode;
import dev.galacticraft.mod.content.block.entity.machine.LaserWavelength;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Sodium 0.6 &amp; Iris safe volumetric laser beam renderer for both
 * {@link dev.galacticraft.mod.content.block.entity.machine.BeamReceiverBlockEntity}
 * and {@link dev.galacticraft.mod.content.block.entity.machine.BeamReflectorBlockEntity}.
 * Renders a white-hot inner optical core, a wavelength-colored outer halo, and animated
 * energy pulses traveling from emitter to target with zero per-frame object allocations.
 */
@Environment(EnvType.CLIENT)
public class BeamNodeBlockEntityRenderer<T extends BlockEntity & BeamNode> implements BlockEntityRenderer<T> {

    public BeamNodeBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(@NotNull T be, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.isBeamRenderActive()) {
            return;
        }
        Vec3 endWorld = be.getBeamRenderEndPos();
        if (endWorld == null) {
            return;
        }
        Vec3 startWorld = be.getApertureWorldPos();
        double ox = be.getBlockPos().getX();
        double oy = be.getBlockPos().getY();
        double oz = be.getBlockPos().getZ();

        float sx = (float) (startWorld.x - ox);
        float sy = (float) (startWorld.y - oy);
        float sz = (float) (startWorld.z - oz);
        float ex = (float) (endWorld.x - ox);
        float ey = (float) (endWorld.y - oy);
        float ez = (float) (endWorld.z - oz);

        float dx = ex - sx;
        float dy = ey - sy;
        float dz = ez - sz;
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (length < 0.05F) {
            return;
        }

        // Orthonormal basis perpendicular to beam axis (zero Vec3 allocations)
        float invLen = 1.0F / length;
        float dirX = dx * invLen;
        float dirY = dy * invLen;
        float dirZ = dz * invLen;

        // Pick non-collinear up vector
        float upX = Math.abs(dirY) < 0.95F ? 0.0F : 1.0F;
        float upY = Math.abs(dirY) < 0.95F ? 1.0F : 0.0F;
        float upZ = 0.0F;

        // side1 = normalize(dir x up)
        float s1x = dirY * upZ - dirZ * upY;
        float s1y = dirZ * upX - dirX * upZ;
        float s1z = dirX * upY - dirY * upX;
        float s1Len = Mth.sqrt(s1x * s1x + s1y * s1y + s1z * s1z);
        if (s1Len < 1.0E-5F) {
            return;
        }
        s1x /= s1Len;
        s1y /= s1Len;
        s1z /= s1Len;

        // side2 = dir x side1
        float s2x = dirY * s1z - dirZ * s1y;
        float s2y = dirZ * s1x - dirX * s1z;
        float s2z = dirX * s1y - dirY * s1x;

        LaserWavelength wl = be.getRenderedWavelength();
        float r = wl.getRed();
        float g = wl.getGreen();
        float b = wl.getBlue();

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float time = (gameTime % 24000L) + partialTick;
        boolean transferring = be.getLastTransferredGj() > 0L;
        float powerScale = transferring ? Mth.clamp(be.getLastTransferredGj() / 1600.0F, 0.55F, 1.35F) : 0.32F;
        float breathe = 1.0F + 0.12F * Mth.sin(time * 0.22F);

        float coreRadius = (transferring ? 0.036F : 0.014F) * powerScale;
        float haloRadius = (transferring ? 0.095F : 0.036F) * powerScale * breathe;
        float haloAlpha = transferring ? 0.45F : 0.24F;

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        // Crossed volumetric beam quads: Outer Wavelength Halo
        emitBeamQuad(vc, mat, sx, sy, sz, ex, ey, ez, s1x * haloRadius, s1y * haloRadius, s1z * haloRadius, r, g, b, haloAlpha);
        emitBeamQuad(vc, mat, sx, sy, sz, ex, ey, ez, s2x * haloRadius, s2y * haloRadius, s2z * haloRadius, r, g, b, haloAlpha);

        // Crossed volumetric beam quads: White-Hot Inner Core
        emitBeamQuad(vc, mat, sx, sy, sz, ex, ey, ez, s1x * coreRadius, s1y * coreRadius, s1z * coreRadius,
                0.78F + 0.22F * r, 0.78F + 0.22F * g, 0.78F + 0.22F * b, transferring ? 0.92F : 0.65F);
        emitBeamQuad(vc, mat, sx, sy, sz, ex, ey, ez, s2x * coreRadius, s2y * coreRadius, s2z * coreRadius,
                0.78F + 0.22F * r, 0.78F + 0.22F * g, 0.78F + 0.22F * b, transferring ? 0.92F : 0.65F);

        // Animated traveling photon energy pulses along the beam when actively transferring power
        if (!transferring) {
            return;
        }
        float pulseRadius = haloRadius * 1.45F;
        int pulseCount = Math.max(1, Math.min(4, (int) (length / 10.0F) + 1));
        for (int i = 0; i < pulseCount; i++) {
            float t0 = ((time * 0.045F) + (i / (float) pulseCount)) % 1.0F;
            float t1 = Math.min(1.0F, t0 + (1.8F / length));
            float px0 = sx + dx * t0;
            float py0 = sy + dy * t0;
            float pz0 = sz + dz * t0;
            float px1 = sx + dx * t1;
            float py1 = sy + dy * t1;
            float pz1 = sz + dz * t1;
            emitBeamQuad(vc, mat, px0, py0, pz0, px1, py1, pz1, s1x * pulseRadius, s1y * pulseRadius, s1z * pulseRadius, r, g, b, 0.55F);
            emitBeamQuad(vc, mat, px0, py0, pz0, px1, py1, pz1, s2x * pulseRadius, s2y * pulseRadius, s2z * pulseRadius, r, g, b, 0.55F);
        }
    }

    private static void emitBeamQuad(VertexConsumer vc, Matrix4f mat,
                                     float sx, float sy, float sz,
                                     float ex, float ey, float ez,
                                     float ox, float oy, float oz,
                                     float r, float g, float b, float a) {
        vc.addVertex(mat, sx - ox, sy - oy, sz - oz).setColor(r, g, b, a);
        vc.addVertex(mat, sx + ox, sy + oy, sz + oz).setColor(r, g, b, a);
        vc.addVertex(mat, ex + ox, ey + oy, ez + oz).setColor(r, g, b, a);
        vc.addVertex(mat, ex - ox, ey - oy, ez - oz).setColor(r, g, b, a);

        // Back face so beam is visible from every viewing angle
        vc.addVertex(mat, ex - ox, ey - oy, ez - oz).setColor(r, g, b, a);
        vc.addVertex(mat, ex + ox, ey + oy, ez + oz).setColor(r, g, b, a);
        vc.addVertex(mat, sx + ox, sy + oy, sz + oz).setColor(r, g, b, a);
        vc.addVertex(mat, sx - ox, sy - oy, sz - oz).setColor(r, g, b, a);
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull T be) {
        return be.isBeamRenderActive();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
