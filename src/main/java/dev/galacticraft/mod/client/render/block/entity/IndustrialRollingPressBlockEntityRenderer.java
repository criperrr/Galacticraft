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
import dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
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
 * Dynamic BER for the {@code 2x1x1} Industrial Rolling Press:
 * displays the physical ingot on the anvil/rollers when idle, drops the hydraulic die press while
 * rolling, and shows the finished rolled sheet on the right discharge rollers.
 */
@Environment(EnvType.CLIENT)
public class IndustrialRollingPressBlockEntityRenderer implements BlockEntityRenderer<IndustrialRollingPressBlockEntity> {
    private final ItemRenderer itemRenderer;

    public IndustrialRollingPressBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull IndustrialRollingPressBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(
            @NotNull IndustrialRollingPressBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        poseStack.pushPose();
        IndustrialMultiblockRenderHelper.applyFacingTransform(poseStack, be.getSubZoneFacing());

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.25F;
        boolean active = be.isActiveRolling();

        // Hydraulic ram head descending onto ingot only when active
        float drop = active ? (Mth.abs(Mth.sin(t)) * 0.26F) : 0.0F;
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack,
                buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER)),
                0.30F, 0.72F - drop, 0.22F, 0.74F, 0.86F - drop, 0.78F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );

        // Input ingot visible on left anvil bed
        ItemStack inStack = be.getClientInputStack();
        if (!inStack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.52F, 0.44F, 0.50F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.45F, 0.45F, active ? 0.28F : 0.45F);
            this.itemRenderer.renderStatic(inStack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // Finished rolled plate visible on right discharge rollers (HEAD block)
        ItemStack outStack = be.getClientOutputStack();
        if (!outStack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.38F, 0.54F, 0.50F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.48F, 0.48F, 0.48F);
            this.itemRenderer.renderStatic(outStack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        poseStack.popPose();
    }
}
