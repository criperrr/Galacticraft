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

package dev.galacticraft.mod.client.gui.screen.manual;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight, 60 FPS, Sodium/Iris-safe 3D isometric cubic voxel planet renderer.
 * Renders every celestial body as a crisp shaded 3D voxel cube with:
 * <ul>
 *   <li>Dedicated 3-panel pixel-art surface + polar + cloud strip textures per planet</li>
 *   <li>Directional sunlight + warm sunlit limb + cool deep-space nightside terminator shading</li>
 *   <li>Translucent rotating outer 3D cloud / atmospheric shell</li>
 *   <li>Multi-layer atmospheric glow halo and back/front split 3D rings (Saturn, Uranus, Station)</li>
 *   <li>Dark obsidian-amber {@code ?} silhouette for undiscovered celestial bodies</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class PlanetVoxelCubeRenderer {
    public record BodyVisual(
            @NotNull ResourceLocation stripTexture,
            int glowRgb,
            int rimRgb,
            boolean hasClouds,
            boolean hasRings,
            int ringRgb
    ) {
    }

    private static final Map<String, BodyVisual> VISUALS = new HashMap<>();

    // Top-down isometric pitch (~34 deg) matching the approved tablet aesthetic
    private static final float ISO_PITCH = 0.59F;
    // Key directional sunlight vector (normalized, upper-right-front)
    private static final float SUN_X = 0.58F;
    private static final float SUN_Y = 0.72F;
    private static final float SUN_Z = 0.38F;

    // 8 unit cube vertices
    private static final float[][] CUBE_VERTS = {
            {-1, -1, -1}, {1, -1, -1}, {1, 1, -1}, {-1, 1, -1},
            {-1, -1, 1}, {1, -1, 1}, {1, 1, 1}, {-1, 1, 1}
    };

    // 6 faces: [v0, v1, v2, v3, nx, ny, nz, isPole] (CCW outward winding in right-handed space)
    private static final int[][] CUBE_FACES = {
            {3, 7, 6, 2, 0, 1, 0, 1},   // +Y Top Pole
            {0, 1, 5, 4, 0, -1, 0, 1},  // -Y Bottom Pole
            {4, 5, 6, 7, 0, 0, 1, 0},   // +Z Front
            {1, 0, 3, 2, 0, 0, -1, 0},  // -Z Back
            {5, 1, 2, 6, 1, 0, 0, 0},   // +X Right
            {0, 4, 7, 3, -1, 0, 0, 0}   // -X Left
    };

    static {
        reg("earth", 0x38BDF8, 0x93E6FF, true, false, 0);
        reg("overworld", 0x38BDF8, 0x93E6FF, true, false, 0);
        reg("station", 0x38BDF8, 0xBAE6FD, false, true, 0x7DD3FC);
        reg("moon", 0x94A3B8, 0xE2E8F0, false, false, 0);
        reg("mars", 0xFB923C, 0xFDBA74, true, false, 0);
        reg("phobos", 0xA8A29E, 0xD6D3D1, false, false, 0);
        reg("deimos", 0xA8A29E, 0xD6D3D1, false, false, 0);
        reg("asteroid", 0x94A3B8, 0xCBD5E1, false, false, 0);
        reg("asteroids", 0x94A3B8, 0xCBD5E1, false, false, 0);
        reg("mercury", 0xFBBF24, 0xFDE68A, false, false, 0);
        reg("venus", 0xF59E0B, 0xFEF08A, true, false, 0);
        reg("jupiter", 0xFB923C, 0xFED7AA, true, false, 0);
        reg("io", 0xFACC15, 0xFF7A28, false, false, 0);
        reg("europa", 0x7DD3FC, 0xE0F2FE, false, false, 0);
        reg("ganymede", 0xA8A29E, 0xE2E8F0, false, false, 0);
        reg("callisto", 0x94A3B8, 0xCBD5E1, false, false, 0);
        reg("saturn", 0xFCD34D, 0xFEF3C7, true, true, 0xFDE68A);
        reg("titan", 0xF59E0B, 0xFDE68A, true, false, 0);
        reg("enceladus", 0x7DD3FC, 0xE0F2FE, false, false, 0);
        reg("uranus", 0x22D3EE, 0xCFFAFE, true, true, 0x67E8F9);
        reg("titania", 0x94A3B8, 0xE2E8F0, false, false, 0);
        reg("oberon", 0x94A3B8, 0xCBD5E1, false, false, 0);
        reg("neptune", 0x3B82F6, 0x93C5FD, true, false, 0);
        reg("triton", 0x93C5FD, 0xE0F2FE, false, false, 0);
    }

    private static void reg(String id, int glowRgb, int rimRgb, boolean clouds, boolean rings, int ringRgb) {
        String texKey = "overworld".equals(id) ? "earth" : ("asteroids".equals(id) ? "asteroid" : id);
        VISUALS.put(id, new BodyVisual(
                Constant.id("textures/gui/tablet/planets/cube_" + texKey + ".png"),
                glowRgb, rimRgb, clouds, rings, ringRgb
        ));
    }

    private PlanetVoxelCubeRenderer() {
    }

    public static @NotNull BodyVisual visualFor(@NotNull String bodyPath) {
        BodyVisual direct = VISUALS.get(bodyPath);
        if (direct != null) {
            return direct;
        }
        String lower = bodyPath.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("station") || lower.contains("satellite")) {
            return VISUALS.get("station");
        }
        return VISUALS.get("moon");
    }

    /**
     * Renders a realistic 3D shaded cubic voxel planet at {@code (cx, cy)} with half-extent {@code halfSize}.
     * Safe inside GuiGraphics scissors and under Sodium 0.6 / Iris.
     */
    public static void renderPlanetCube(
            @NotNull GuiGraphics graphics,
            @NotNull Font font,
            @NotNull String bodyPath,
            float cx,
            float cy,
            float halfSize,
            float yawRadians,
            boolean discovered,
            boolean showLargeRim
    ) {
        BodyVisual vis = visualFor(bodyPath);
        graphics.flush();

        // 1. Multi-layer atmospheric glow halo behind the cube
        int glowBase = discovered ? vis.glowRgb() : 0xF59E0B;
        drawSoftHalo(graphics, cx, cy, halfSize * (showLargeRim ? 2.15F : 1.75F), glowBase, showLargeRim ? 0.34F : 0.24F);

        // 2. Back half of tilted 3D planetary rings (behind cube)
        if (discovered && vis.hasRings()) {
            drawRingHalf(graphics, cx, cy + halfSize * 0.08F, halfSize, vis.ringRgb(), true, showLargeRim);
        }

        // 3. Textured, directionally shaded 3D voxel planet cube
        drawShadedCubeLayer(graphics, vis, cx, cy, halfSize, yawRadians, discovered, false);

        // 4. Translucent rotating outer 3D cloud / atmosphere shell (slightly larger, faster yaw)
        if (discovered && vis.hasClouds()) {
            drawShadedCubeLayer(graphics, vis, cx, cy, halfSize * 1.075F, yawRadians * 1.26F + 0.35F, true, true);
        }

        // 5. Front half of tilted 3D planetary rings (in front of cube)
        if (discovered && vis.hasRings()) {
            drawRingHalf(graphics, cx, cy + halfSize * 0.08F, halfSize, vis.ringRgb(), false, showLargeRim);
        }

        // 6. Undiscovered '?' golden badge centered over dark cube silhouette
        if (!discovered) {
            float txtScale = Mth.clamp(halfSize / 9.5F, 0.85F, 2.2F);
            GCGuiTheme.drawScaledText(graphics, font, Component.literal("?"), Math.round(cx), Math.round(cy - 3.5F * txtScale), 0xFFFBBF24, txtScale, 1, Math.round(halfSize * 2));
        }
    }

    private static void drawSoftHalo(@NotNull GuiGraphics g, float cx, float cy, float maxR, int rgb, float maxAlpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f mat = g.pose().last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        int r = (rgb >> 16) & 0xFF;
        int gr = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int aCenter = Mth.clamp(Math.round(maxAlpha * 255.0F), 0, 255);
        buf.addVertex(mat, cx, cy, 0.0F).setColor(r, gr, b, aCenter);
        int segs = 28;
        for (int i = 0; i <= segs; i++) {
            float ang = (Mth.TWO_PI * i) / segs;
            buf.addVertex(mat, cx + Mth.cos(ang) * maxR, cy + Mth.sin(ang) * maxR, 0.0F).setColor(r, gr, b, 0);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());
        RenderSystem.disableBlend();
    }

    private static void drawRingHalf(@NotNull GuiGraphics g, float cx, float cy, float halfSize, int rgb, boolean backHalf, boolean large) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f mat = g.pose().last().pose();
        int r = (rgb >> 16) & 0xFF;
        int gr = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;

        float tilt = -0.26F;
        float cosT = Mth.cos(tilt);
        float sinT = Mth.sin(tilt);
        float startAng = backHalf ? Mth.PI : 0.0F;
        float endAng = backHalf ? Mth.TWO_PI : Mth.PI;
        int segs = large ? 24 : 16;

        // 2 concentric icy ring bands (inner translucent + outer bright)
        float[][] bands = {
                {1.38F, 1.66F, backHalf ? 0.34F : 0.56F},
                {1.72F, 2.08F, backHalf ? 0.52F : 0.84F}
        };
        for (float[] band : bands) {
            float rInX = halfSize * band[0];
            float rInY = halfSize * band[0] * 0.30F;
            float rOutX = halfSize * band[1];
            float rOutY = halfSize * band[1] * 0.30F;
            int alpha = Math.round(band[2] * 255.0F);
            BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i <= segs; i++) {
                float ang = Mth.lerp((float) i / segs, startAng, endAng);
                float ca = Mth.cos(ang);
                float sa = Mth.sin(ang);
                // Sunlit side of the ring shines brighter than shadow side
                float shade = 0.72F + 0.28F * Mth.clamp(ca * 0.7F - sa * 0.3F, -1.0F, 1.0F);
                int cr = Mth.clamp(Math.round(r * shade), 0, 255);
                int cg = Mth.clamp(Math.round(gr * shade), 0, 255);
                int cb = Mth.clamp(Math.round(b * shade), 0, 255);

                float ix = ca * rInX;
                float iy = sa * rInY;
                float ox = ca * rOutX;
                float oy = sa * rOutY;
                buf.addVertex(mat, cx + ix * cosT - iy * sinT, cy + ix * sinT + iy * cosT, 0.0F).setColor(cr, cg, cb, alpha);
                buf.addVertex(mat, cx + ox * cosT - oy * sinT, cy + ox * sinT + oy * cosT, 0.0F).setColor(cr, cg, cb, alpha);
            }
            BufferUploader.drawWithShader(buf.buildOrThrow());
        }
        RenderSystem.disableBlend();
    }

    private static void drawShadedCubeLayer(
            @NotNull GuiGraphics g,
            @NotNull BodyVisual vis,
            float cx,
            float cy,
            float halfSize,
            float yaw,
            boolean discovered,
            boolean cloudShell
    ) {
        float cosY = Mth.cos(yaw);
        float sinY = Mth.sin(yaw);
        float cosP = Mth.cos(ISO_PITCH);
        float sinP = Mth.sin(ISO_PITCH);

        float[] px = new float[8];
        float[] py = new float[8];
        float[] pz = new float[8];
        for (int i = 0; i < 8; i++) {
            float vx = CUBE_VERTS[i][0];
            float vy = CUBE_VERTS[i][1];
            float vz = CUBE_VERTS[i][2];
            float rx = vx * cosY - vz * sinY;
            float rz = vx * sinY + vz * cosY;
            float ry = vy * cosP - rz * sinP;
            float dz = vy * sinP + rz * cosP;
            px[i] = cx + rx * halfSize;
            py[i] = cy - ry * halfSize;
            pz[i] = dz;
        }

        // Depth-sort visible faces back-to-front
        Integer[] order = {0, 1, 2, 3, 4, 5};
        float[] faceDepth = new float[6];
        for (int f = 0; f < 6; f++) {
            int[] fv = CUBE_FACES[f];
            faceDepth[f] = (pz[fv[0]] + pz[fv[1]] + pz[fv[2]] + pz[fv[3]]) * 0.25F;
        }
        Arrays.sort(order, Comparator.comparingDouble(f -> faceDepth[f]));

        Matrix4f mat = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();

        if (discovered) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, vis.stripTexture());
        } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
        }

        BufferBuilder buf = Tesselator.getInstance().begin(
                VertexFormat.Mode.QUADS,
                discovered ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR
        );
        boolean anyFace = false;

        for (int f : order) {
            int[] fv = CUBE_FACES[f];
            int i0 = fv[0], i1 = fv[1], i2 = fv[2], i3 = fv[3];
            // Screen-space signed area backface cull
            float cross = (px[i1] - px[i0]) * (py[i2] - py[i0]) - (py[i1] - py[i0]) * (px[i2] - px[i0]);
            if (cross >= 0.0F) {
                continue;
            }
            anyFace = true;

            // Rotate face normal into view space for realistic directional sunlight + cool ambient terminator!
            float nx = fv[4], ny = fv[5], nz = fv[6];
            float rnx = nx * cosY - nz * sinY;
            float rnz = nx * sinY + nz * cosY;
            float rny = ny * cosP - rnz * sinP;
            float vnz = ny * sinP + rnz * cosP;

            float ndotl = Mth.clamp(rnx * SUN_X + rny * SUN_Y + vnz * SUN_Z, 0.0F, 1.0F);
            // Warm sunlit key + cool space nightside shadow + subtle atmospheric rim lift
            float rimBoost = (1.0F - Mth.clamp(vnz, 0.0F, 1.0F)) * 0.16F;
            float rf = Mth.clamp(0.30F + ndotl * 0.78F + rimBoost * 0.6F, 0.0F, 1.0F);
            float gf = Mth.clamp(0.34F + ndotl * 0.74F + rimBoost * 0.75F, 0.0F, 1.0F);
            float bf = Mth.clamp(0.44F + ndotl * 0.64F + rimBoost, 0.0F, 1.0F);

            if (discovered) {
                float u0;
                float u1;
                if (cloudShell) {
                    u0 = 2.0F / 3.0F + 0.002F;
                    u1 = 1.0F - 0.002F;
                } else if (fv[7] == 1) {
                    u0 = 1.0F / 3.0F + 0.002F;
                    u1 = 2.0F / 3.0F - 0.002F;
                } else {
                    u0 = 0.002F;
                    u1 = 1.0F / 3.0F - 0.002F;
                }
                int cr = Math.round(rf * 255.0F);
                int cg = Math.round(gf * 255.0F);
                int cb = Math.round(bf * 255.0F);
                int ca = cloudShell ? 230 : 255;

                buf.addVertex(mat, px[i0], py[i0], 0.0F).setUv(u0, 1.0F).setColor(cr, cg, cb, ca);
                buf.addVertex(mat, px[i1], py[i1], 0.0F).setUv(u1, 1.0F).setColor(cr, cg, cb, ca);
                buf.addVertex(mat, px[i2], py[i2], 0.0F).setUv(u1, 0.0F).setColor(cr, cg, cb, ca);
                buf.addVertex(mat, px[i3], py[i3], 0.0F).setUv(u0, 0.0F).setColor(cr, cg, cb, ca);
            } else {
                int cr = Math.round((18 + ndotl * 24));
                int cg = Math.round((26 + ndotl * 32));
                int cb = Math.round((42 + ndotl * 46));
                buf.addVertex(mat, px[i0], py[i0], 0.0F).setColor(cr, cg, cb, 245);
                buf.addVertex(mat, px[i1], py[i1], 0.0F).setColor(cr, cg, cb, 245);
                buf.addVertex(mat, px[i2], py[i2], 0.0F).setColor(cr, cg, cb, 245);
                buf.addVertex(mat, px[i3], py[i3], 0.0F).setColor(cr, cg, cb, 245);
            }
        }

        if (anyFace) {
            BufferUploader.drawWithShader(buf.buildOrThrow());
        }

        // Crisp subtle edge highlight (amber wireframe for undiscovered '?' worlds, faint atmospheric rim for known)
        if (!cloudShell) {
            int edgeCol = discovered ? ManualTabletTheme.withAlpha(vis.rimRgb(), 0x3A) : 0xAAF59E0B;
            for (int f : order) {
                int[] fv = CUBE_FACES[f];
                int i0 = fv[0], i1 = fv[1], i2 = fv[2], i3 = fv[3];
                float cross = (px[i1] - px[i0]) * (py[i2] - py[i0]) - (py[i1] - py[i0]) * (px[i2] - px[i0]);
                if (cross >= 0.0F) {
                    continue;
                }
                GCGuiTheme.drawSegment(g, px[i0], py[i0], px[i1], py[i1], 1, edgeCol);
                GCGuiTheme.drawSegment(g, px[i1], py[i1], px[i2], py[i2], 1, edgeCol);
                GCGuiTheme.drawSegment(g, px[i2], py[i2], px[i3], py[i3], 1, edgeCol);
                GCGuiTheme.drawSegment(g, px[i3], py[i3], px[i0], py[i0], 1, edgeCol);
            }
        }

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
