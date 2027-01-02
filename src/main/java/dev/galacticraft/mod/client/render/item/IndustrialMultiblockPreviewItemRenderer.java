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

package dev.galacticraft.mod.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.content.item.IndustrialMultiblockPreviewItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders a live isometric 3D miniature of any formed GC5 industrial multiblock directly from its
 * real {@link BakedModel} inside JEI, REI, EMI, and inventory slots.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialMultiblockPreviewItemRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
    public static final IndustrialMultiblockPreviewItemRenderer INSTANCE = new IndustrialMultiblockPreviewItemRenderer();

    private static final float COS_45 = 0.70710678F;
    private static final float COS_30 = 0.8660254F;
    private static final float COS_45_SIN_30 = 0.35355339F;

    private IndustrialMultiblockPreviewItemRenderer() {
    }

    @Override
    public void render(
            ItemStack stack,
            ItemDisplayContext mode,
            PoseStack matrices,
            MultiBufferSource vertexConsumers,
            int light,
            int overlay
    ) {
        Minecraft mc = Minecraft.getInstance();
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();

        ResourceLocation bpId = IndustrialMultiblockPreviewItem.getBlueprintId(stack);
        IndustrialMultiblockBlueprint bp = bpId != null ? IndustrialMultiblockRegistry.get(bpId) : null;

        BlockState state = null;
        float sizeX = 1.0F;
        float sizeY = 1.0F;
        float sizeZ = 1.0F;
        float centerX = 0.5F;
        float centerY = 0.5F;
        float centerZ = 0.5F;

        if (bp != null) {
            Block formed = BuiltInRegistries.BLOCK.get(bp.id());
            if (formed != Blocks.AIR) {
                state = formed.defaultBlockState();
                sizeX = Math.max(1.0F, bp.sizeX());
                sizeY = Math.max(1.0F, bp.sizeY());
                sizeZ = Math.max(1.0F, bp.sizeZ());
                Vec3i master = bp.masterLocalPos();
                centerX = sizeX * 0.5F - master.getX();
                centerY = sizeY * 0.5F - master.getY();
                centerZ = sizeZ * 0.5F - master.getZ();
            } else {
                state = IndustrialMultiblockRegistry.coreBlockFor(bp.category()).defaultBlockState();
            }
        }
        if (state == null) {
            state = GCBlocks.METALLURGY_CORE.defaultBlockState();
        }

        BakedModel model = dispatcher.getBlockModel(state);
        if (model == mc.getModelManager().getMissingModel()) {
            Block fallback = bp != null ? IndustrialMultiblockRegistry.coreBlockFor(bp.category()) : GCBlocks.METALLURGY_CORE;
            state = fallback.defaultBlockState();
            model = dispatcher.getBlockModel(state);
            sizeX = 1.0F;
            sizeY = 1.0F;
            sizeZ = 1.0F;
            centerX = 0.5F;
            centerY = 0.5F;
            centerZ = 0.5F;
        }

        float maxExtent = Math.max(1.0F, Math.max(sizeX, Math.max(sizeY, sizeZ)));
        float normScale = 1.0F / maxExtent;

        matrices.pushPose();
        switch (mode) {
            case GUI -> {
                float projX = COS_45 * (sizeX + sizeZ);
                float projY = COS_30 * sizeY + COS_45_SIN_30 * (sizeX + sizeZ);
                float isoExtent = Math.max(1.0F, Math.max(projX, projY));
                float guiScale = 0.94F / isoExtent;
                matrices.translate(0.5F, 0.5F, 0.5F);
                matrices.mulPose(Axis.XP.rotationDegrees(30.0F));
                matrices.mulPose(Axis.YP.rotationDegrees(225.0F));
                matrices.scale(guiScale, guiScale, guiScale);
            }
            case GROUND -> {
                float s = 0.45F * normScale;
                matrices.translate(0.5F, 0.45F, 0.5F);
                matrices.scale(s, s, s);
            }
            case FIXED -> {
                float s = 0.68F * normScale;
                matrices.translate(0.5F, 0.5F, 0.5F);
                matrices.mulPose(Axis.YP.rotationDegrees(180.0F));
                matrices.scale(s, s, s);
            }
            default -> {
                float s = 0.45F * normScale;
                matrices.translate(0.5F, 0.5F, 0.5F);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0F));
                matrices.scale(s, s, s);
            }
        }
        matrices.translate(-centerX, -centerY, -centerZ);

        dispatcher.getModelRenderer().renderModel(
                matrices.last(),
                vertexConsumers.getBuffer(ItemBlockRenderTypes.getRenderType(state, false)),
                state,
                model,
                1.0F, 1.0F, 1.0F,
                light,
                overlay
        );
        matrices.popPose();
    }
}
