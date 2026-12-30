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
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic BER for the {@code 3x2x2} Vacuum Metallurgical Infuser (VIM):
 * renders 4-stage mechanical assembly, levitating spinning ingots &amp; orbiting dopant granules,
 * counter-rotating RF copper induction rings, volumetric plasma sparks, external diegetic OLED
 * telemetry panel, and client-side particles/hum.
 */
@Environment(EnvType.CLIENT)
public class VacuumMetallurgicInfuserBlockEntityRenderer implements BlockEntityRenderer<VacuumMetallurgicInfuserBlockEntity> {
    private final ItemRenderer itemRenderer;
    private final Font font;

    public VacuumMetallurgicInfuserBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull VacuumMetallurgicInfuserBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull VacuumMetallurgicInfuserBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        poseStack.pushPose();
        IndustrialMultiblockRenderHelper.applyFacingTransform(poseStack, be.getSubZoneFacing());

        if (be.isAssembling()) {
            IndustrialMultiblockRenderHelper.renderFourStageAssembly(
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_COIL);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;
        boolean active = be.isActiveInfusing();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickVacuumInfuser(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
        }

        ItemStack base = be.getClientBaseStack();
        ItemStack dopant = be.getClientDopantStack();
        ItemStack output = be.getClientOutputStack();

        // 1. Base ingot resting on crucible hearth (idle) or levitating & spinning inside RF field (active)
        if (!base.isEmpty()) {
            poseStack.pushPose();
            float levitateY = active ? (1.24F + Mth.sin(t * 1.1F) * 0.07F) : 0.86F;
            poseStack.translate(0.50F, levitateY, 0.94F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(t * 0.95F));
                poseStack.mulPose(Axis.ZP.rotation(Mth.sin(t * 0.7F) * 0.18F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            poseStack.scale(0.46F, 0.46F, 0.46F);
            this.itemRenderer.renderStatic(base, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 2. Dopant charge: resting beside ingot when idle, or orbiting in magnetic plasma stream when active!
        if (!dopant.isEmpty()) {
            poseStack.pushPose();
            if (active) {
                float ox = 0.50F + Mth.cos(t * 1.9F) * 0.22F;
                float oz = 0.94F + Mth.sin(t * 1.9F) * 0.22F;
                float oy = 1.24F + Mth.cos(t * 1.4F) * 0.08F;
                poseStack.translate(ox, oy, oz);
                poseStack.mulPose(Axis.YP.rotation(-t * 2.2F));
                poseStack.scale(0.28F, 0.28F, 0.28F);
            } else {
                poseStack.translate(0.50F, 0.86F, 0.72F);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
                poseStack.scale(0.32F, 0.32F, 0.32F);
            }
            this.itemRenderer.renderStatic(dopant, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 3. Finished sintered alloy ingot on front-right airlock roller tray
        if (!output.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.56F, 1.05F, 0.52F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(output, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 4. Active RF induction plasma core, counter-rotating magnetic rings & volumetric plasma filaments
        if (active) {
            float pulse = 0.55F + 0.45F * Mth.sin(t * 2.6F);
            VertexConsumer coilVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_COIL));
            // Inner levitation plasma column
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, coilVc,
                    0.28F, 1.02F, 0.72F, 0.72F, 1.46F, 1.16F,
                    LightTexture.FULL_BRIGHT,
                    0.28F + 0.42F * pulse, 0.88F, 1.0F, 0.26F + 0.16F * pulse
            );

            // Counter-rotating upper & lower RF magnetic containment rings
            VertexConsumer copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
            for (int ring = 0; ring < 2; ring++) {
                poseStack.pushPose();
                float ry = ring == 0 ? 1.08F : 1.40F;
                poseStack.translate(0.50F, ry, 0.94F);
                poseStack.mulPose(Axis.YP.rotation(ring == 0 ? t * 1.6F : -t * 1.6F));
                IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.32F, -0.025F, -0.32F, -0.24F, 0.025F, 0.32F, LightTexture.FULL_BRIGHT, 0.70F, 0.95F, 1.0F, 1.0F);
                IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, 0.24F, -0.025F, -0.32F, 0.32F, 0.025F, 0.32F, LightTexture.FULL_BRIGHT, 0.70F, 0.95F, 1.0F, 1.0F);
                IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.24F, -0.025F, -0.32F, 0.24F, 0.025F, -0.24F, LightTexture.FULL_BRIGHT, 0.70F, 0.95F, 1.0F, 1.0F);
                IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.24F, -0.025F, 0.24F, 0.24F, 0.025F, 0.32F, LightTexture.FULL_BRIGHT, 0.70F, 0.95F, 1.0F, 1.0F);
                poseStack.popPose();
            }

            // Volumetric cyan plasma filaments linking coils to levitating ingot
            emitPlasmaFilament(poseStack, buffer.getBuffer(RenderType.lightning()), 0.50F, 1.00F, 0.94F, 0.48F, 0.30F, 0.90F * pulse, 1.0F);
        }

        // 5. External Diegetic Aerospace OLED Console (front-left lectern: X:-14.2..-5.8, Y:14.8..20.4, Z:2.0)
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isPumpEngaged(), energy, 160L, !output.isEmpty());
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isPumpEngaged(), energy, 160L);
        int pa = be.getVacuumPressurePa();
        String telemetry = pa < 1000 ? (pa + "Pa VAC") : ((pa / 1000) + "kPa ATM");
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                -14.2F, 14.8F, 2.0F, 8.4F, 5.6F, 3.2F, 22.5F,
                "VIM", badge, badgeCol, telemetry,
                prog, energy, VacuumMetallurgicInfuserBlockEntity.ENERGY_CAPACITY, 0xFF38D9F5
        );

        poseStack.popPose();
    }

    private static void emitPlasmaFilament(PoseStack poseStack, VertexConsumer vc, float cx, float y0, float cz, float h, float r, float g, float b) {
        PoseStack.Pose p = poseStack.last();
        float hw = 0.042F;
        float y1 = y0 + h;
        float a = 0.72F;
        vc.addVertex(p, cx - hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx - hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx - hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(p, cx - hw, y0, cz).setColor(r, g, b, a);

        vc.addVertex(p, cx, y0, cz - hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y1, cz - hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y1, cz - hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(p, cx, y0, cz - hw).setColor(r, g, b, a);
    }
}
