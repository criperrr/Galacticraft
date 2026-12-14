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

package dev.galacticraft.mod.client.render.astro.aurora;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import dev.galacticraft.mod.client.render.astro.AstroSkyEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * Procedural 3D Aurora Borealis renderer inspired by LabyMod Atmosphere and Real Sky.
 * Renders multi-layered undulating geomagnetic light curtains with vertical ray striations
 * and smooth vertical spectral color gradients (oxygen green to cyan to nitrogen violet/crimson)
 * in very cold biomes at night.
 */
public class AuroraRenderer {
    private static final int RIBBON_COUNT = 4;
    private static final int HORIZONTAL_SEGMENTS = 48;
    private static final int COLS = HORIZONTAL_SEGMENTS + 1;
    private static final float[] HEIGHT_FRACS = {0.0F, 0.16F, 0.55F, 1.0F};
    private static final int ROWS = HEIGHT_FRACS.length;
    private static final float[] ALPHA_PROFILE = {0.0F, 1.0F, 0.42F, 0.0F};

    private static final Random SCRATCH_RANDOM = new Random();
    private static final float[][] VX = new float[ROWS][COLS];
    private static final float[][] VY = new float[ROWS][COLS];
    private static final float[][] VZ = new float[ROWS][COLS];
    private static final float[][] CA = new float[ROWS][COLS];
    private static final float[] ROW_R = new float[ROWS];
    private static final float[] ROW_G = new float[ROWS];
    private static final float[] ROW_B = new float[ROWS];

    public static void render(Matrix4f horizontalMatrix) {
        ClientLevel level = AstroSkyEngine.getWorld();
        AuroraManager.update(level);

        float visibility = AuroraManager.getVisibility();
        if (visibility <= 0.005F || horizontalMatrix == null) {
            return;
        }

        AuroraManager.Palette palette = AuroraManager.getPalette();
        SCRATCH_RANDOM.setSeed(AuroraManager.getLayoutSeed());

        // Precompute vertical spectral palette once per frame (4 rows instead of 4 * 49 * 4 allocations)
        for (int j = 0; j < ROWS; j++) {
            float hFrac = HEIGHT_FRACS[j];
            if (hFrac < 0.45F) {
                float t = hFrac / 0.45F;
                ROW_R[j] = Mth.lerp(t, palette.lowColor.x, palette.midColor.x);
                ROW_G[j] = Mth.lerp(t, palette.lowColor.y, palette.midColor.y);
                ROW_B[j] = Mth.lerp(t, palette.lowColor.z, palette.midColor.z);
            } else {
                float t = (hFrac - 0.45F) / 0.55F;
                ROW_R[j] = Mth.lerp(t, palette.midColor.x, palette.highColor.x);
                ROW_G[j] = Mth.lerp(t, palette.midColor.y, palette.highColor.y);
                ROW_B[j] = Mth.lerp(t, palette.midColor.z, palette.highColor.z);
            }
        }

        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float time = level != null
                ? ((Math.floorMod(level.getGameTime(), 72_000L) + partialTick) * 0.05F)
                : 0.0F;

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
        );
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        try {
            BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

            for (int r = 0; r < RIBBON_COUNT; r++) {
                float baseRadius = 115.0F + r * 26.0F + SCRATCH_RANDOM.nextFloat() * 14.0F;
                float baseY = 38.0F + r * 8.5F + SCRATCH_RANDOM.nextFloat() * 10.0F;
                float curtainHeight = 36.0F + SCRATCH_RANDOM.nextFloat() * 24.0F;
                float arcStartDeg = -105.0F + (SCRATCH_RANDOM.nextFloat() - 0.5F) * 40.0F;
                float arcSpanDeg = 145.0F + SCRATCH_RANDOM.nextFloat() * 65.0F;
                float phaseOffset = SCRATCH_RANDOM.nextFloat() * Mth.TWO_PI;
                float speed = 0.24F + SCRATCH_RANDOM.nextFloat() * 0.18F;
                float ribbonAlpha = visibility * (0.42F - r * 0.055F);

                renderRibbon(
                        bb,
                        horizontalMatrix,
                        baseRadius,
                        baseY,
                        curtainHeight,
                        arcStartDeg,
                        arcSpanDeg,
                        phaseOffset,
                        speed,
                        time,
                        ribbonAlpha
                );
            }

            MeshData mesh = bb.build();
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
            }
        } finally {
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
        }
    }

    private static void renderRibbon(
            BufferBuilder bb,
            Matrix4f matrix,
            float baseRadius,
            float baseY,
            float curtainHeight,
            float arcStartDeg,
            float arcSpanDeg,
            float phaseOffset,
            float speed,
            float time,
            float baseAlpha
    ) {
        for (int i = 0; i < COLS; i++) {
            float u = (float) i / (float) HORIZONTAL_SEGMENTS;
            // Smooth fade at both ends of the ribbon arc
            float endFade = Mth.sin(u * Mth.PI);
            endFade = endFade * endFade;

            float angleRad = (arcStartDeg + u * arcSpanDeg) * Mth.DEG_TO_RAD;
            float sinAngle = Mth.sin(angleRad);
            float cosAngle = Mth.cos(angleRad);

            // Layered organic wave undulation
            float wave1 = Mth.sin(u * 9.5F + time * speed + phaseOffset);
            float wave2 = Mth.sin(u * 19.0F - time * speed * 0.65F + phaseOffset * 1.7F);
            float radialOffset = (wave1 * 14.0F + wave2 * 6.5F);
            float yWave = Mth.cos(u * 6.2F + time * speed * 0.5F + phaseOffset) * 5.0F;

            // Vertical ray striations shimmering along magnetic field lines
            float ray1 = 0.5F + 0.5F * Mth.sin(u * 42.0F + time * 1.35F + phaseOffset);
            float ray2 = 0.5F + 0.5F * Mth.sin(u * 73.0F - time * 0.95F + phaseOffset * 2.3F);
            float rayIntensity = 0.52F + 0.48F * (ray1 * 0.65F + ray2 * 0.35F);

            float radius = baseRadius + radialOffset;
            float baseX = sinAngle * radius;
            float baseZ = -cosAngle * radius;

            // Slight inward tilt as curtain rises (perspective of geomagnetic field lines)
            float tiltScale = 0.08F;

            for (int j = 0; j < ROWS; j++) {
                float hFrac = HEIGHT_FRACS[j];
                float h = hFrac * curtainHeight;
                float rScale = 1.0F - hFrac * tiltScale;
                float topWave = Mth.sin(u * 13.0F + time * speed * 1.2F + hFrac * 2.0F) * (3.5F * hFrac);

                VX[j][i] = baseX * rScale + cosAngle * topWave;
                VY[j][i] = baseY + yWave + h;
                VZ[j][i] = baseZ * rScale + sinAngle * topWave;
                CA[j][i] = Mth.clamp(baseAlpha * endFade * ALPHA_PROFILE[j] * rayIntensity, 0.0F, 1.0F);
            }
        }

        for (int j = 0; j < ROWS - 1; j++) {
            float r0 = ROW_R[j];
            float g0 = ROW_G[j];
            float b0 = ROW_B[j];
            float r1 = ROW_R[j + 1];
            float g1 = ROW_G[j + 1];
            float b1 = ROW_B[j + 1];
            for (int i = 0; i < HORIZONTAL_SEGMENTS; i++) {
                // Triangle 1
                bb.addVertex(matrix, VX[j][i], VY[j][i], VZ[j][i]).setColor(r0, g0, b0, CA[j][i]);
                bb.addVertex(matrix, VX[j][i + 1], VY[j][i + 1], VZ[j][i + 1]).setColor(r0, g0, b0, CA[j][i + 1]);
                bb.addVertex(matrix, VX[j + 1][i + 1], VY[j + 1][i + 1], VZ[j + 1][i + 1]).setColor(r1, g1, b1, CA[j + 1][i + 1]);

                // Triangle 2
                bb.addVertex(matrix, VX[j][i], VY[j][i], VZ[j][i]).setColor(r0, g0, b0, CA[j][i]);
                bb.addVertex(matrix, VX[j + 1][i + 1], VY[j + 1][i + 1], VZ[j + 1][i + 1]).setColor(r1, g1, b1, CA[j + 1][i + 1]);
                bb.addVertex(matrix, VX[j + 1][i], VY[j + 1][i], VZ[j + 1][i]).setColor(r1, g1, b1, CA[j + 1][i]);
            }
        }
    }
}
