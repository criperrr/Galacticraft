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
import dev.galacticraft.machinelib.api.machine.configuration.IOFace;
import dev.galacticraft.machinelib.api.transfer.ResourceFlow;
import dev.galacticraft.machinelib.api.transfer.ResourceType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Dynamic, discrete world-space 3D I/O port faceplate and thin LED-ring overlay renderer.
 *
 * <p>Renders cleanly inside the recessed metallic 3D connector housing of each industrial machine port
 * (zero z-fighting, Sodium/Iris-safe), dynamically switching texture and fullbright LED ring tint
 * whenever the player reconfigures a port's {@link MultiblockPortMode} or MachineLib {@link IOFace}.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialPortOverlayRenderer {
    private static final double MAX_RENDER_DIST_SQ = 24.0 * 24.0;
    private static final float BASE_OFFSET = 0.0065F;
    private static final float LED_OFFSET = 0.0085F;

    private static final ResourceLocation TEX_DISABLED = Constant.id("textures/block/machine_v5/io_port_disabled.png");
    private static final ResourceLocation TEX_ENERGY = Constant.id("textures/block/machine_v5/io_port_energy.png");
    private static final ResourceLocation TEX_ITEM_IN = Constant.id("textures/block/machine_v5/io_port_item_in.png");
    private static final ResourceLocation TEX_ITEM_OUT = Constant.id("textures/block/machine_v5/io_port_item_out.png");
    private static final ResourceLocation TEX_ITEM_BOTH = Constant.id("textures/block/machine_v5/io_port_item_both.png");
    private static final ResourceLocation TEX_FLUID_IN = Constant.id("textures/block/machine_v5/io_port_fluid_in.png");
    private static final ResourceLocation TEX_FLUID_OUT = Constant.id("textures/block/machine_v5/io_port_fluid_out.png");
    private static final ResourceLocation TEX_LED_RING = Constant.id("textures/block/machine_v5/io_port_led_ring.png");

    private IndustrialPortOverlayRenderer() {
    }

    /**
     * Canonical NORTH-space physical connector faceplate location on a formed machine model.
     *
     * @param portNumber 1-based blueprint port index
     * @param face       outward face direction in canonical NORTH model space
     * @param xPx        center X in model pixels (for NORTH/SOUTH/UP/DOWN) or plane X (for EAST/WEST)
     * @param yPx        center Y in model pixels (for NORTH/SOUTH/EAST/WEST) or plane Y (for UP/DOWN)
     * @param zPx        center Z in model pixels (for EAST/WEST/UP/DOWN) or plane Z (for NORTH/SOUTH)
     * @param sizePx     square faceplate side length in model pixels (e.g. {@code 8.0F} or {@code 9.0F})
     */
    public record PortFaceSpec(
            int portNumber,
            @NotNull Direction face,
            float xPx,
            float yPx,
            float zPx,
            float sizePx
    ) {
    }

    public static boolean isWithinRenderDistance(@NotNull BlockPos masterPos) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double dx = (masterPos.getX() + 0.5) - cam.x;
        double dy = (masterPos.getY() + 1.0) - cam.y;
        double dz = (masterPos.getZ() + 0.5) - cam.z;
        return dx * dx + dy * dy + dz * dz <= MAX_RENDER_DIST_SQ;
    }

    /**
     * Converts a MachineLib {@link IOFace} (used on single/2x1x1 machines such as the Rolling Press)
     * into the unified {@link MultiblockPortMode} visual state.
     */
    public static @NotNull MultiblockPortMode fromIoFace(@NotNull IOFace ioFace) {
        ResourceType type = ioFace.getType();
        ResourceFlow flow = ioFace.getFlow();
        if (type == ResourceType.NONE || flow == null) {
            return MultiblockPortMode.DISABLED;
        }
        return switch (type) {
            case ENERGY -> MultiblockPortMode.ENERGY_IN;
            case FLUID -> flow == ResourceFlow.OUTPUT ? MultiblockPortMode.FLUID_OUT : MultiblockPortMode.FLUID_IN;
            case ITEM, ANY -> switch (flow) {
                case INPUT -> MultiblockPortMode.ITEM_IN;
                case OUTPUT -> MultiblockPortMode.ITEM_OUT;
                default -> MultiblockPortMode.ITEM_BOTH;
            };
            default -> MultiblockPortMode.DISABLED;
        };
    }

    /**
     * Renders a single dynamic I/O port faceplate and (when enabled) its thin fullbright LED ring.
     *
     * <p>Caller must have already applied {@link IndustrialMultiblockRenderHelper#applyFacingTransform}.
     */
    public static void renderPortOverlay(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            @NotNull PortFaceSpec spec,
            @NotNull MultiblockPortMode mode,
            int packedLight
    ) {
        float cx = spec.xPx() / 16.0F;
        float cy = spec.yPx() / 16.0F;
        float cz = spec.zPx() / 16.0F;
        float half = (spec.sizePx() * 0.5F) / 16.0F;

        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();

        // Pass 1: World-lit discrete metallic faceplate (changes glyph / blanking plate dynamically)
        VertexConsumer baseVc = buffers.getBuffer(RenderType.entityCutoutNoCull(textureFor(mode)));
        emitFaceQuad(baseVc, m, pose, spec.face(), cx, cy, cz, half, BASE_OFFSET, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);

        // Pass 2: Thin fullbright segmented LED ring tinted by active mode color (off when DISABLED)
        if (mode.isEnabled()) {
            int argb = mode.badgeColor();
            float r = ((argb >> 16) & 0xFF) / 255.0F;
            float g = ((argb >> 8) & 0xFF) / 255.0F;
            float b = (argb & 0xFF) / 255.0F;
            VertexConsumer ledVc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX_LED_RING));
            emitFaceQuad(ledVc, m, pose, spec.face(), cx, cy, cz, half, LED_OFFSET, LightTexture.FULL_BRIGHT, r, g, b, 0.92F);
        }
    }

    private static @NotNull ResourceLocation textureFor(@NotNull MultiblockPortMode mode) {
        return switch (mode) {
            case DISABLED -> TEX_DISABLED;
            case ENERGY_IN -> TEX_ENERGY;
            case ITEM_IN -> TEX_ITEM_IN;
            case ITEM_OUT -> TEX_ITEM_OUT;
            case ITEM_BOTH -> TEX_ITEM_BOTH;
            case FLUID_IN -> TEX_FLUID_IN;
            case FLUID_OUT -> TEX_FLUID_OUT;
        };
    }

    private static void emitFaceQuad(
            VertexConsumer vc,
            Matrix4f m,
            PoseStack.Pose pose,
            Direction face,
            float cx,
            float cy,
            float cz,
            float h,
            float out,
            int light,
            float r,
            float g,
            float b,
            float a
    ) {
        switch (face) {
            case NORTH -> {
                float z = cz - out;
                quad(vc, m, pose, cx + h, cy - h, z, cx - h, cy - h, z, cx - h, cy + h, z, cx + h, cy + h, z, 0, 0, -1, light, r, g, b, a);
            }
            case SOUTH -> {
                float z = cz + out;
                quad(vc, m, pose, cx - h, cy - h, z, cx + h, cy - h, z, cx + h, cy + h, z, cx - h, cy + h, z, 0, 0, 1, light, r, g, b, a);
            }
            case WEST -> {
                float x = cx - out;
                quad(vc, m, pose, x, cy - h, cz - h, x, cy - h, cz + h, x, cy + h, cz + h, x, cy + h, cz - h, -1, 0, 0, light, r, g, b, a);
            }
            case EAST -> {
                float x = cx + out;
                quad(vc, m, pose, x, cy - h, cz + h, x, cy - h, cz - h, x, cy + h, cz - h, x, cy + h, cz + h, 1, 0, 0, light, r, g, b, a);
            }
            case UP -> {
                float y = cy + out;
                quad(vc, m, pose, cx - h, y, cz + h, cx + h, y, cz + h, cx + h, y, cz - h, cx - h, y, cz - h, 0, 1, 0, light, r, g, b, a);
            }
            case DOWN -> {
                float y = cy - out;
                quad(vc, m, pose, cx - h, y, cz - h, cx + h, y, cz - h, cx + h, y, cz + h, cx - h, y, cz + h, 0, -1, 0, light, r, g, b, a);
            }
        }
    }

    private static void quad(
            VertexConsumer vc,
            Matrix4f m,
            PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int light,
            float r, float g, float b, float a
    ) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
