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

package dev.galacticraft.mod.client.render;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.misc.footprint.Footprint;
import dev.galacticraft.mod.misc.footprint.FootprintManager;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FootprintRenderer {
    private static final ResourceLocation FOOTPRINT_TEXTURE = Constant.id("textures/misc/footprint.png");
    private static final double MAX_RENDER_DIST_SQR = 64.0 * 64.0;
    private static final float FOOTPRINT_SCALE = 0.5F;

    public static void renderFootprints(WorldRenderContext context) {
        context.profiler().push("footprints");
        Optional<ResourceKey<DimensionType>> dimKey = context.world().dimensionTypeRegistration().unwrapKey();
        if (dimKey.isEmpty()) {
            context.profiler().pop();
            return;
        }
        ResourceLocation dimActive = dimKey.get().location();
        Vec3 cameraPos = context.camera().getPosition();
        PoseStack poseStack = context.matrixStack();

        BufferBuilder buffer = null;
        Matrix4f baseMatrix = poseStack.last().pose();

        for (List<Footprint> footprintList : context.world().galacticraft$getFootprintManager().getFootprints().values()) {
            for (Footprint footprint : footprintList) {
                if (!footprint.dimension.equals(dimActive)) {
                    continue;
                }
                double dx = footprint.position.x - cameraPos.x;
                double dy = footprint.position.y - cameraPos.y;
                double dz = footprint.position.z - cameraPos.z;
                if (dx * dx + dy * dy + dz * dz > MAX_RENDER_DIST_SQR) {
                    continue;
                }

                if (buffer == null) {
                    buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                }

                float ageScale = Mth.clamp(1.0F - footprint.age / (float) Footprint.MAX_AGE, 0.0F, 1.0F);
                float cx = (float) dx;
                float cy = (float) dy + 0.01F * ageScale;
                float cz = (float) dz;

                float rotation = 45.0F * Mth.DEG_TO_RAD - footprint.rotation;
                for (int i = 3; i >= 0; i--) {
                    float vx = cx + Mth.sin(rotation) * FOOTPRINT_SCALE;
                    float vz = cz + Mth.cos(rotation) * FOOTPRINT_SCALE;
                    buffer.addVertex(baseMatrix, vx, cy, vz)
                            .setUv(i / 2, (i == 0 || i == 3) ? 1 : 0)
                            .setColor(ageScale, ageScale, ageScale, ageScale);
                    rotation += Mth.HALF_PI;
                }
            }
        }

        if (buffer != null) {
            MeshData mesh = buffer.build();
            if (mesh != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                RenderSystem.setShaderTexture(0, FootprintRenderer.FOOTPRINT_TEXTURE);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.depthMask(true);
                RenderSystem.enableDepthTest();
                RenderSystem.disableCull();
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(
                        GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
                );
                try {
                    BufferUploader.drawWithShader(mesh);
                } finally {
                    RenderSystem.enableCull();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableBlend();
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        }

        context.profiler().pop();
    }

    public static void setFootprints(long chunk, List<Footprint> prints) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        FootprintManager manager = level.galacticraft$getFootprintManager();
        List<Footprint> footprintList = manager.getFootprints().get(chunk);

        if (footprintList == null) {
            footprintList = new ArrayList<>();
        }

        footprintList.addAll(prints);
        manager.getFootprints().put(chunk, footprintList);
    }
}