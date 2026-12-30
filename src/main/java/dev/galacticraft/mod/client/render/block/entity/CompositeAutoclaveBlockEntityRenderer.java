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
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Composite Autoclave:
 * renders 4-stage mechanical assembly, physical idle composite precursors inside the front porthole,
 * and active locking handwheel rotation + amber curing glow when pressurized.
 */
@Environment(EnvType.CLIENT)
public class CompositeAutoclaveBlockEntityRenderer implements BlockEntityRenderer<CompositeAutoclaveBlockEntity> {
    private final ItemRenderer itemRenderer;

    public CompositeAutoclaveBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull CompositeAutoclaveBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull CompositeAutoclaveBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_STEEL);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;
        boolean active = be.isActiveCuring();

        ItemStack preview = be.getClientPreviewStack();
        if (!preview.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.50F, 1.06F, 0.24F);
            poseStack.scale(0.36F, 0.36F, 0.36F);
            this.itemRenderer.renderStatic(preview, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        ItemStack output = be.getClientOutputStack();
        if (!output.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.56F, 1.02F, 0.50F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(output, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // Front hatch locking wheel (turns when active/pressurizing)
        poseStack.pushPose();
        poseStack.translate(0.50F, 1.06F, 0.04F);
        if (active) {
            poseStack.mulPose(Axis.ZP.rotation(Mth.sin(t) * 0.25F));
        }
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack,
                buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER)),
                -0.14F, -0.025F, -0.02F, 0.14F, 0.025F, 0.02F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack,
                buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER)),
                -0.025F, -0.14F, -0.02F, 0.025F, 0.14F, 0.02F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();

        // Active thermal curing glow behind glass porthole
        if (active) {
            float pulse = 0.60F + 0.40F * Mth.sin(t * 1.8F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN)),
                    0.30F, 0.84F, 0.10F, 0.70F, 1.28F, 0.16F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.62F, 0.22F, 0.35F * pulse
            );
        }

        poseStack.popPose();
    }
}
