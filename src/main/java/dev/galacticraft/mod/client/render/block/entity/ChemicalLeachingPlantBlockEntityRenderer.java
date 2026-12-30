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
import dev.galacticraft.mod.content.block.entity.machine.ChemicalLeachingPlantBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic BER for the {@code 3x2x2} Chemical Leaching Plant:
 * renders 4-stage mechanical assembly, visible idle ore inside the glass vat, dynamic reagent fluid fill,
 * and a spinning steel agitator impeller when actively leaching.
 */
@Environment(EnvType.CLIENT)
public class ChemicalLeachingPlantBlockEntityRenderer implements BlockEntityRenderer<ChemicalLeachingPlantBlockEntity> {
    private final ItemRenderer itemRenderer;

    public ChemicalLeachingPlantBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull ChemicalLeachingPlantBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull ChemicalLeachingPlantBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_ACID_GLASS);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float spin = ((gameTime % 24000L) + partialTick) * 0.35F;
        boolean active = be.isActiveLeaching();

        // Spinning steel impeller shaft + blades inside vat
        poseStack.pushPose();
        poseStack.translate(0.50F, 1.15F, 0.90F);
        if (active) {
            poseStack.mulPose(Axis.YP.rotation(spin));
        }
        var steelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.04F, -0.45F, -0.04F, 0.04F, 0.55F, 0.04F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.32F, -0.38F, -0.04F, 0.32F, -0.28F, 0.04F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // Physical ore inside vat
        ItemStack ore = be.getClientOreStack();
        if (!ore.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.50F, active ? 0.95F : 0.72F, 0.88F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(-spin * 0.6F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(ore, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // Dynamic reagent bath level inside translucent acid vat
        float fill = be.getClientAcidFill();
        if (fill > 0.01F) {
            float topY = 0.62F + fill * 0.95F;
            boolean acid = be.isClientSulfuric();
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_ACID_GLASS)),
                    0.10F, 0.60F, 0.30F, 0.90F, topY, 1.50F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    acid ? 0.82F : 0.28F,
                    acid ? 0.96F : 0.66F,
                    acid ? 0.25F : 0.95F,
                    0.58F
            );
        }

        poseStack.popPose();
    }
}
