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
import com.mojang.math.Axis;
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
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
 * Dynamic BER for the {@code 3x2x2} Vacuum Metallurgical Infuser:
 * renders 4-stage mechanical assembly, physical idle ingots resting on the hearth inside the borosilicate
 * vacuum bell, and active levitating sintering + induction coil glow when running.
 */
@Environment(EnvType.CLIENT)
public class VacuumMetallurgicInfuserBlockEntityRenderer implements BlockEntityRenderer<VacuumMetallurgicInfuserBlockEntity> {
    private final ItemRenderer itemRenderer;

    public VacuumMetallurgicInfuserBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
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
        float t = ((gameTime % 24000L) + partialTick) * 0.12F;
        boolean active = be.isActiveInfusing();

        ItemStack base = be.getClientBaseStack();
        ItemStack dopant = be.getClientDopantStack();
        ItemStack output = be.getClientOutputStack();

        if (!base.isEmpty()) {
            poseStack.pushPose();
            float levitateY = active ? (1.20F + Mth.sin(t) * 0.08F) : 0.90F;
            poseStack.translate(0.50F, levitateY, 0.94F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(t * 0.85F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            poseStack.scale(0.45F, 0.45F, 0.45F);
            this.itemRenderer.renderStatic(base, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        if (!dopant.isEmpty() && !active) {
            poseStack.pushPose();
            poseStack.translate(0.50F, 0.90F, 0.72F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.32F, 0.32F, 0.32F);
            this.itemRenderer.renderStatic(dopant, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        if (!output.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.56F, 1.02F, 0.55F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(output, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // Active induction plasma halo inside glass vacuum bell (only when actively infusing)
        if (active) {
            float pulse = 0.55F + 0.45F * Mth.sin(t * 2.4F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_COIL)),
                    0.26F, 1.04F, 0.72F, 0.74F, 1.42F, 1.16F,
                    LightTexture.FULL_BRIGHT,
                    0.35F + 0.45F * pulse, 0.85F, 1.0F, 0.28F + 0.18F * pulse
            );
        }

        poseStack.popPose();
    }
}
