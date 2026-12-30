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
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Diegetic world-space external OLED telemetry panel renderer for GC5 industrial machines.
 *
 * <p>Renders a crisp, fullbright aerospace OLED readout flush inside each machine's angled front
 * console bezel (zero z-fighting, Sodium/Iris-safe), displaying machine tag, live state badge,
 * physical process telemetry (°C/K, Pa/bar, pH, tonnes), animated progress bar, and energy bar.
 * Automatically distance-culled beyond 14 blocks to maintain zero distant FPS overhead.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialDiegeticDisplayRenderer {
    private static final ResourceLocation TEX_WHITE = Constant.id("textures/block/machine_v5/ui_white.png");
    private static final double MAX_RENDER_DIST_SQ = 14.0 * 14.0;

    private static final int COL_BG = 0xFF070D16;
    private static final int COL_BORDER = 0xFF1F4B66;
    private static final int COL_TRACK = 0xFF132030;
    private static final int COL_HEADER = 0xFFCBD5E1;
    private static final int COL_TELEMETRY = 0xFF7DD3FC;
    private static final int COL_DIM = 0xFF8FA3B8;

    private static final int COL_RUN = 0xFF34D399;
    private static final int COL_WAIT = 0xFFF5A623;
    private static final int COL_IDLE = 0xFF64748B;
    private static final int COL_NO_PWR = 0xFFEF4444;

    private IndustrialDiegeticDisplayRenderer() {
    }

    /**
     * Renders an external aerospace OLED telemetry screen aligned with a JSON-modeled angled monitor box.
     *
     * <p>Caller must already have applied the machine's facing transform ({@code applyFacingTransform}),
     * so all model-pixel coordinates are in canonical NORTH ({@code -Z} front) space.
     *
     * @param x0Px       left edge of monitor box in model pixels (e.g. {@code -14.2f})
     * @param y0Px       bottom edge of monitor box in model pixels (e.g. {@code 14.8f})
     * @param zFrontPx   front ({@code -Z}) face of monitor box in model pixels (e.g. {@code 2.0f})
     * @param widthPx    monitor width in model pixels (e.g. {@code 8.4f})
     * @param heightPx   monitor height in model pixels (e.g. {@code 5.6f})
     * @param depthPx    monitor depth in model pixels (e.g. {@code 3.2f})
     * @param angleDeg   X-axis tilt matching JSON model {@code rotation.angle} (e.g. {@code 22.5f})
     */
    public static void renderOledPanel(
            @NotNull Font font,
            @NotNull BlockPos masterPos,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            float x0Px,
            float y0Px,
            float zFrontPx,
            float widthPx,
            float heightPx,
            float depthPx,
            float angleDeg,
            @NotNull String machineCode,
            @NotNull String statusBadge,
            int statusColor,
            @NotNull String telemetryLine,
            float progressRatio,
            long energyAmount,
            long energyCapacity,
            int accentColor
    ) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double dx = (masterPos.getX() + 0.5) - cam.x;
        double dy = (masterPos.getY() + 1.0) - cam.y;
        double dz = (masterPos.getZ() + 0.5) - cam.z;
        if (dx * dx + dy * dy + dz * dz > MAX_RENDER_DIST_SQ) {
            return;
        }

        float px = (x0Px + widthPx * 0.5F) / 16.0F;
        float py = y0Px / 16.0F;
        float pz = (zFrontPx + depthPx) / 16.0F;

        // Virtual 2D OLED canvas resolution (crisp 10x pixel density -> ~84x56 virtual px)
        final float canvasW = 84.0F;
        final float canvasH = 56.0F;
        float worldW = (widthPx - 0.5F) / 16.0F;
        float worldH = (heightPx - 0.5F) / 16.0F;

        poseStack.pushPose();
        poseStack.translate(px, py, pz);
        if (angleDeg != 0.0F) {
            poseStack.mulPose(Axis.XP.rotationDegrees(angleDeg));
        }
        // Center of front (-Z) face, proud by 0.0085 blocks (~0.136px) to avoid any z-fighting
        poseStack.translate(0.0F, (heightPx * 0.5F) / 16.0F, -(depthPx / 16.0F) - 0.0085F);
        // Flip Y around Y-axis so +X points viewer-right and +Z points outward toward viewer
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        // Map virtual canvas [0..canvasW, 0..canvasH] with +Y downward (matching Minecraft Font)
        poseStack.scale(worldW / canvasW, -worldH / canvasH, 1.0F);
        poseStack.translate(-canvasW * 0.5F, -canvasH * 0.5F, 0.0F);

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_WHITE));
        PoseStack.Pose p = poseStack.last();
        Matrix4f m = p.pose();

        // 1. Matte dark OLED screen backdrop + thin aerospace bezel frame
        fillRect(vc, m, p, 0.0F, 0.0F, canvasW, canvasH, 0.0F, COL_BG);
        fillRect(vc, m, p, 0.0F, 0.0F, canvasW, 1.6F, 0.0008F, accentColor);
        fillRect(vc, m, p, 0.0F, canvasH - 1.2F, canvasW, canvasH, 0.0008F, COL_BORDER);
        fillRect(vc, m, p, 0.0F, 1.6F, 1.2F, canvasH - 1.2F, 0.0008F, COL_BORDER);
        fillRect(vc, m, p, canvasW - 1.2F, 1.6F, canvasW, canvasH - 1.2F, 0.0008F, COL_BORDER);

        // Status pill backing (top right)
        fillRect(vc, m, p, 52.0F, 4.0F, 80.5F, 13.5F, 0.0008F, COL_TRACK);
        fillRect(vc, m, p, 52.0F, 4.0F, 54.0F, 13.5F, 0.0012F, statusColor);

        // Subtle horizontal divider under header
        fillRect(vc, m, p, 3.0F, 15.5F, canvasW - 3.0F, 16.4F, 0.0008F, 0xFF173147);

        // 2. Progress bar (Y: 32..38.5)
        float prog = Mth.clamp(progressRatio, 0.0F, 1.0F);
        fillRect(vc, m, p, 3.5F, 32.5F, 59.0F, 38.5F, 0.0008F, COL_TRACK);
        if (prog > 0.005F) {
            fillRect(vc, m, p, 4.3F, 33.3F, 4.3F + (53.9F * prog), 37.7F, 0.0014F, accentColor);
        }

        // 3. Energy bar (Y: 44.5..50.5)
        float eng = energyCapacity > 0L ? Mth.clamp((float) energyAmount / (float) energyCapacity, 0.0F, 1.0F) : 0.0F;
        int engColor = eng < 0.15F ? COL_NO_PWR : (eng < 0.40F ? COL_WAIT : COL_RUN);
        fillRect(vc, m, p, 3.5F, 44.5F, 59.0F, 50.5F, 0.0008F, COL_TRACK);
        if (eng > 0.005F) {
            fillRect(vc, m, p, 4.3F, 45.3F, 4.3F + (53.9F * eng), 49.7F, 0.0014F, engColor);
        }

        // 4. Crisp fullbright OLED text layer (z = +0.0025F, cleanly proud of backdrop & bars)
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.0025F);
        Matrix4f tm = poseStack.last().pose();

        // Header: machine code (left) + status badge (right)
        font.drawInBatch(machineCode, 3.5F, 5.2F, COL_HEADER, false, tm, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        font.drawInBatch(statusBadge, 55.5F, 5.2F, statusColor, false, tm, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);

        // Telemetry line (temperature / pressure / vacuum / pH / force)
        font.drawInBatch(telemetryLine, 3.5F, 19.2F, COL_TELEMETRY, false, tm, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);

        // Right-aligned bar percentages / kJ
        int pct = Math.round(prog * 100.0F);
        font.drawInBatch(pct + "%", 61.5F, 31.8F, prog > 0.0F ? COL_HEADER : COL_DIM, false, tm, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);

        String energyLabel = formatCompactEnergy(energyAmount);
        font.drawInBatch(energyLabel, 61.5F, 43.8F, engColor, false, tm, buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);

        poseStack.popPose();
        poseStack.popPose();
    }

    public static int resolveStatusColor(boolean active, boolean enabled, long energyAmount, long minEnergy) {
        if (active) {
            return COL_RUN;
        }
        if (energyAmount < minEnergy) {
            return COL_NO_PWR;
        }
        return enabled ? COL_WAIT : COL_IDLE;
    }

    public static @NotNull String resolveStatusBadge(boolean active, boolean enabled, long energyAmount, long minEnergy, boolean hasOutput) {
        if (active) {
            return "RUN";
        }
        if (energyAmount < minEnergy) {
            return "PWR!";
        }
        if (hasOutput) {
            return "DONE";
        }
        return enabled ? "RDY" : "OFF";
    }

    private static @NotNull String formatCompactEnergy(long amount) {
        if (amount >= 10_000L) {
            return (amount / 1000L) + "k";
        }
        if (amount >= 1_000L) {
            long tenths = (amount % 1000L) / 100L;
            return (amount / 1000L) + "." + tenths + "k";
        }
        return amount + "J";
    }

    private static void fillRect(
            VertexConsumer vc,
            Matrix4f m,
            PoseStack.Pose p,
            float x0,
            float y0,
            float x1,
            float y1,
            float z,
            int argb
    ) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        vc.addVertex(m, x0, y0, z).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0.0F, 0.0F, 1.0F);
        vc.addVertex(m, x0, y1, z).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0.0F, 0.0F, 1.0F);
        vc.addVertex(m, x1, y1, z).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0.0F, 0.0F, 1.0F);
        vc.addVertex(m, x1, y0, z).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0.0F, 0.0F, 1.0F);
    }
}
