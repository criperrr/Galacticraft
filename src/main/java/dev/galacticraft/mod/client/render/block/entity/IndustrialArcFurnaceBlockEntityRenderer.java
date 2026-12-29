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
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Motion-only BlockEntityRenderer for the {@code 3x2x2} Industrial Arc Furnace.
 *
 * <p>When assembled ({@code ASSEMBLING=false}), the entire static {@code 3x2x2} hull is baked in chunk VBOs
 * by Sodium via {@code models/block/machine_v5/industrial_arc_furnace.json}, and this BER renders ONLY
 * articulated mechanisms: 3 descending graphite electrodes, double-sided volumetric electric arc, glowing
 * molten metal bath, rotating physical arc lever, and sliding quench drawer.
 *
 * <p>During the 4-stage mechanical assembly ({@code ASSEMBLING=true}, {@code 0..80 ticks}), renders the
 * physical 4-stage assembly sequence: (1) chassis frame locks, (2) copper busbars/glass/ports slide &amp; bolt,
 * (3) crucible hearth &amp; electrode gantry seat on rails, (4) LEDs &amp; panel boot-up.
 */
@Environment(EnvType.CLIENT)
public class IndustrialArcFurnaceBlockEntityRenderer implements BlockEntityRenderer<IndustrialArcFurnaceBlockEntity> {
    private static final ResourceLocation TEX_STEEL = Constant.id("textures/block/machine_v5/industrial_steel.png");
    private static final ResourceLocation TEX_IRON = Constant.id("textures/block/machine_v5/dark_iron.png");
    private static final ResourceLocation TEX_COPPER = Constant.id("textures/block/machine_v5/machined_copper.png");
    private static final ResourceLocation TEX_AMBER = Constant.id("textures/block/machine_v5/safety_amber.png");
    private static final ResourceLocation TEX_MOLTEN = Constant.id("textures/block/machine_v5/molten_metal_emissive.png");

    public IndustrialArcFurnaceBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull IndustrialArcFurnaceBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int packedLight,
            int packedOverlay
    ) {
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.stepClientAnimation(gameTime);

        poseStack.pushPose();
        // Rotate around master block center (0.5, 0, 0.5) to match canonical NORTH front (-Z)
        poseStack.translate(0.5, 0.0, 0.5);
        Direction facing = be.getSubZoneFacing();
        float yaw = switch (facing) {
            case SOUTH -> 180.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(-0.5, 0.0, -0.5);

        float phase = be.getLevel() != null
                ? ((Math.floorMod(be.getLevel().getGameTime(), 2400L) + partialTick) * 0.15F)
                : 0.0F;

        boolean assemblingState = be.getBlockState().hasProperty(dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock.ASSEMBLING)
                && be.getBlockState().getValue(dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock.ASSEMBLING);
        if (be.isAssembling() || assemblingState) {
            renderFourStageMechanicalAssembly(be, partialTick, poseStack, buffers, packedLight, packedOverlay);
        } else {
            renderArticulatedMechanisms(be, partialTick, phase, poseStack, buffers, packedLight, packedOverlay);
        }

        poseStack.popPose();
    }

    /**
     * 4-stage mechanical assembly animation (never grows from the floor):
     * Stage 1 (0-25%): Chassis beams lock inward.
     * Stage 2 (25-50%): Copper busbars, chamber glazing &amp; I/O ports slide and bolt into sockets.
     * Stage 3 (50-80%): Crucible hearth &amp; electrode gantry lower onto rails and weld.
     * Stage 4 (80-100%): Status LEDs &amp; console panel boot up.
     */
    private static void renderFourStageMechanicalAssembly(
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        float t = Mth.clamp((be.getAssemblyTicks() + partialTick) / (float) IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS, 0.0F, 1.0F);
        float s1 = smoothStep(t, 0.00F, 0.25F);
        float s2 = smoothStep(t, 0.25F, 0.50F);
        float s3 = smoothStep(t, 0.50F, 0.80F);
        float s4 = smoothStep(t, 0.80F, 1.00F);

        VertexConsumer steel = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_STEEL));
        // Stage 1: Left & right heavy steel chassis pillars lock inward along X
        float spreadX = (1.0F - s1) * 0.45F;
        emitBox(poseStack, steel, -0.95F - spreadX, 0.0F, 0.05F, -0.15F - spreadX, 1.90F, 1.90F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, steel, 1.15F + spreadX, 0.0F, 0.05F, 1.95F + spreadX, 1.90F, 1.90F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, steel, -0.95F, 1.68F + (1.0F - s1) * 0.35F, 0.05F, 1.95F, 1.95F + (1.0F - s1) * 0.35F, 1.95F, light, overlay, 255, 255, 255, 255);

        // Stage 2: Copper busbars & rear I/O manifolds slide forward into sockets
        if (s2 > 0.01F) {
            VertexConsumer copper = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_COPPER));
            float slideZ = (1.0F - s2) * 0.55F;
            emitBox(poseStack, copper, -0.80F, 0.35F, 1.45F + slideZ, -0.25F, 1.55F, 1.88F + slideZ, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, copper, 1.25F, 0.35F, 1.45F + slideZ, 1.80F, 1.55F, 1.88F + slideZ, light, overlay, 255, 255, 255, 255);
        }

        // Stage 3: Crucible hearth & 3 graphite electrodes lower onto rails + welding flash
        if (s3 > 0.01F) {
            VertexConsumer iron = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_IRON));
            float dropY = (1.0F - s3) * 0.65F;
            emitBox(poseStack, iron, -0.05F, 0.05F, 0.15F, 1.05F, 0.72F, 1.40F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.18F, 1.05F + dropY, 0.42F, 0.30F, 1.72F + dropY, 0.54F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.44F, 1.05F + dropY, 0.56F, 0.56F, 1.72F + dropY, 0.68F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.70F, 1.05F + dropY, 0.42F, 0.82F, 1.72F + dropY, 0.54F, light, overlay, 255, 255, 255, 255);
            if (s3 < 0.95F) {
                emitVolumetricArc(poseStack, buffers.getBuffer(RenderType.lightning()), 0.50F, 0.75F, 0.48F, 0.32F, 1.0F, 0.72F, 0.25F);
            }
        }

        // Stage 4: Panel LEDs & safety amber indicator bar boot up
        if (s4 > 0.01F) {
            VertexConsumer amber = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_AMBER));
            int alpha = (int) (255.0F * s4);
            emitBox(poseStack, amber, -0.85F, 0.20F, 0.02F, -0.25F, 0.65F, 0.08F, LightTexture.FULL_BRIGHT, overlay, 255, 255, 255, alpha);
        }
    }

    private static void renderArticulatedMechanisms(
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            float phase,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        float electrodeDrop = be.getClientElectrodeBlend(partialTick) * 0.38F;
        float drawerOut = be.getClientDrawerBlend(partialTick) * 0.24F;
        // Extend forward along -Z so +35 deg pitches up-forward (ON) and -35 deg pitches down-forward (OFF),
        // keeping both lever poses 100% outside the breaker cabinet front face (z=3.5 px -> 0.219).
        float leverAngle = Mth.lerp(be.getClientLeverBlend(partialTick), -35.0F, 35.0F);

        // Batch ALL TEX_IRON geometry before requesting any other RenderType (BufferSource flushes non-fixed RenderTypes!)
        VertexConsumer iron = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_IRON));

        // 1. Three descending graphite electrodes aligned 1:1 beneath the overhead ceramic insulator collars
        float jitter = be.isActiveSmelting() ? Mth.sin(phase * 9.0F) * 0.012F : 0.0F;
        emitBox(poseStack, iron, 0.19F, 1.04F - electrodeDrop + jitter, 0.41F, 0.31F, 1.64F - electrodeDrop, 0.53F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, iron, 0.44F, 1.02F - electrodeDrop - jitter, 0.53F, 0.56F, 1.64F - electrodeDrop, 0.65F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, iron, 0.69F, 1.04F - electrodeDrop + jitter, 0.41F, 0.81F, 1.64F - electrodeDrop, 0.53F, light, overlay, 255, 255, 255, 255);

        // 2a. Quench drawer iron handle (part of TEX_IRON batch, seated cleanly inside x=21..28.5 bay)
        emitBox(poseStack, iron, 1.44F, 0.44F, 0.04F - drawerOut, 1.65F, 0.52F, 0.10F - drawerOut, light, overlay, 255, 255, 255, 255);

        // 2b. Physical Arc Ignition Lever shaft (TEX_IRON) & knob (TEX_AMBER) mounted flush on breaker cabinet (z=3.5 -> 0.22)
        poseStack.pushPose();
        poseStack.translate(-0.625F, 1.10F, 0.21F);
        poseStack.mulPose(Axis.XP.rotationDegrees(leverAngle));
        emitBox(poseStack, iron, -0.04F, -0.04F, -0.28F, 0.04F, 0.04F, 0.0F, light, overlay, 255, 255, 255, 255);
        VertexConsumer amber = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_AMBER));
        emitBox(poseStack, amber, -0.09F, -0.06F, -0.34F, 0.09F, 0.06F, -0.25F,
                be.isLeverEngaged() ? LightTexture.FULL_BRIGHT : light, overlay, 255, 255, 255, 255);
        poseStack.popPose();

        // 3. Sliding Physical Quench Drawer copper body & copper electrode clamp rings (TEX_COPPER)
        VertexConsumer copper = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_COPPER));
        emitBox(poseStack, copper, 1.32F, 0.24F, 0.10F - drawerOut, 1.77F, 0.72F, 0.50F - drawerOut, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, copper, 0.16F, 1.48F - electrodeDrop, 0.38F, 0.34F, 1.56F - electrodeDrop, 0.56F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, copper, 0.41F, 1.48F - electrodeDrop, 0.50F, 0.59F, 1.56F - electrodeDrop, 0.68F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, copper, 0.66F, 1.48F - electrodeDrop, 0.38F, 0.84F, 1.56F - electrodeDrop, 0.56F, light, overlay, 255, 255, 255, 255);

        // 4. Molten Metal Bath & Volumetric Electric Arc cleanly inside octagonal refractory crucible
        if (be.isActiveSmelting() || be.isClientHasCharge()) {
            VertexConsumer molten = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_MOLTEN));
            float bathY = be.isActiveSmelting() ? 0.64F + Mth.sin(phase * 3.0F) * 0.015F : 0.56F;
            int glowLight = be.isActiveSmelting() ? LightTexture.FULL_BRIGHT : light;
            emitBox(poseStack, molten, 0.11F, 0.48F, 0.36F, 0.89F, bathY, 1.01F, glowLight, overlay, 255, 255, 255, 255);
        }

        if (be.isActiveSmelting()) {
            VertexConsumer lightning = buffers.getBuffer(RenderType.lightning());
            float flicker = 0.78F + 0.22F * Mth.sin(phase * 17.0F);
            emitVolumetricArc(poseStack, lightning, 0.25F, 0.64F, 0.47F, 0.34F, 0.95F * flicker, 0.82F * flicker, 1.0F);
            emitVolumetricArc(poseStack, lightning, 0.50F, 0.64F, 0.59F, 0.36F, 1.0F * flicker, 0.75F * flicker, 0.40F);
            emitVolumetricArc(poseStack, lightning, 0.75F, 0.64F, 0.47F, 0.34F, 0.95F * flicker, 0.82F * flicker, 1.0F);
        }
    }

    /**
     * Emits 32 vertices (2 perpendicular crossed quads, double-sided winding) for a Sodium/Iris-safe
     * volumetric electric arc on {@link RenderType#lightning()}.
     */
    private static void emitVolumetricArc(
            @NotNull PoseStack poseStack,
            @NotNull VertexConsumer vc,
            float cx,
            float y0,
            float cz,
            float height,
            float r,
            float g,
            float b
    ) {
        PoseStack.Pose pose = poseStack.last();
        float hw = 0.055F;
        float y1 = y0 + height;
        float a = 0.85F;
        // Plane 1 (XY) front & back
        vc.addVertex(pose, cx - hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx - hw, y1, cz).setColor(r, g, b, a);

        vc.addVertex(pose, cx - hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx - hw, y0, cz).setColor(r, g, b, a);

        // Plane 2 (ZY) front & back
        vc.addVertex(pose, cx, y0, cz - hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz - hw).setColor(r, g, b, a);

        vc.addVertex(pose, cx, y1, cz - hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz - hw).setColor(r, g, b, a);
    }

    private static float smoothStep(float t, float edge0, float edge1) {
        float x = Mth.clamp((t - edge0) / Math.max(0.001F, edge1 - edge0), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static void emitBox(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            int light, int overlay, int r, int g, int b, int a
    ) {
        PoseStack.Pose p = poseStack.last();
        // Top (+Y)
        quad(vc, p, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, light, overlay, 0, 1, 0);
        // Bottom (-Y)
        quad(vc, p, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, (int) (r * 0.72F), (int) (g * 0.72F), (int) (b * 0.72F), a, light, overlay, 0, -1, 0);
        // North (-Z)
        quad(vc, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, (int) (r * 0.90F), (int) (g * 0.90F), (int) (b * 0.90F), a, light, overlay, 0, 0, -1);
        // South (+Z)
        quad(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, (int) (r * 0.88F), (int) (g * 0.88F), (int) (b * 0.88F), a, light, overlay, 0, 0, 1);
        // West (-X)
        quad(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), a, light, overlay, -1, 0, 0);
        // East (+X)
        quad(vc, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), a, light, overlay, 1, 0, 0);
    }

    private static void quad(
            VertexConsumer vc, PoseStack.Pose p,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3,
            int r, int g, int b, int a, int light, int overlay,
            float nx, float ny, float nz
    ) {
        vc.addVertex(p, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
    }
}
