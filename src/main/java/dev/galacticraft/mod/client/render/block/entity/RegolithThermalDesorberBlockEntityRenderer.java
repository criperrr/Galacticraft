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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Regolith Thermal Desorber:
 * renders 4-stage mechanical assembly, physical idle regolith in the upper feed hopper,
 * rotating heated kiln ember ring when active, and dual condenser gas level bars.
 */
@Environment(EnvType.CLIENT)
public class RegolithThermalDesorberBlockEntityRenderer implements BlockEntityRenderer<RegolithThermalDesorberBlockEntity> {
    private final ItemRenderer itemRenderer;

    public RegolithThermalDesorberBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull RegolithThermalDesorberBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull RegolithThermalDesorberBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_KILN);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.16F;
        boolean active = be.isActiveDesorbing();

        // Visible regolith block sitting in top hopper
        ItemStack reg = be.getClientRegolithStack();
        if (!reg.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.50F, 1.90F, 0.55F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(t * 0.45F));
            }
            poseStack.scale(0.45F, 0.45F, 0.45F);
            this.itemRenderer.renderStatic(reg, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // Active kiln thermal ember glow along rotary drum
        if (active) {
            float pulse = 0.60F + 0.40F * Mth.sin(t * 2.0F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN)),
                    -0.82F, 0.88F, 0.42F, 0.78F, 1.48F, 0.48F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.50F, 0.14F, 0.42F * pulse
            );
        }

        // Dual condenser glass gas levels (front = Solar Volatiles, rear = Helium-3)
        float g1 = be.getClientPrimaryGasFill();
        if (g1 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS)),
                    1.32F, 1.02F, 0.28F, 1.80F, 1.02F + g1 * 0.80F, 0.78F,
                    LightTexture.FULL_BRIGHT, 0.30F, 0.88F, 1.0F, 0.55F
            );
        }
        float g2 = be.getClientSecondaryGasFill();
        if (g2 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS)),
                    1.32F, 1.02F, 1.12F, 1.84F, 1.02F + g2 * 0.80F, 1.82F,
                    LightTexture.FULL_BRIGHT, 0.65F, 0.95F, 0.72F, 0.55F
            );
        }

        poseStack.popPose();
    }
}
