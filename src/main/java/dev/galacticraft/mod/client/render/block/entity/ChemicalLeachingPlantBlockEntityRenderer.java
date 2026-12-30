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
 * Dynamic BER for the {@code 3x2x2} Chemical Leaching Plant:
 * renders 4-stage mechanical assembly, 4-vane spinning steel agitator impeller, agitated ore chunks,
 * swirling translucent reagent bath + left dosing sight column, active dosing flow stream, external
 * diegetic OLED telemetry panel, and client-side bubble/vapor particles &amp; agitation audio.
 */
@Environment(EnvType.CLIENT)
public class ChemicalLeachingPlantBlockEntityRenderer implements BlockEntityRenderer<ChemicalLeachingPlantBlockEntity> {
    private final ItemRenderer itemRenderer;
    private final Font font;

    public ChemicalLeachingPlantBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
        this.font = ctx.getFont();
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
        float spin = ((gameTime % 24000L) + partialTick) * 0.36F;
        boolean active = be.isActiveLeaching();
        boolean acid = be.isClientSulfuric();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickChemicalLeaching(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime, acid);
        }

        // 1. 4-Blade Crossed Spinning Steel Agitator Impeller + Shaft Collar descending from overhead gantry
        poseStack.pushPose();
        poseStack.translate(0.50F, 1.16F, 0.94F);
        if (active) {
            poseStack.mulPose(Axis.YP.rotation(spin));
        }
        var steelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        // Main vertical drive shaft & upper flange collar
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.042F, -0.46F, -0.042F, 0.042F, 0.56F, 0.042F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.08F, 0.14F, -0.08F, 0.08F, 0.22F, 0.08F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        // Crossed 4-vane turbine blades (lower + upper mixing stage!)
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.34F, -0.39F, -0.035F, 0.34F, -0.28F, 0.035F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.035F, -0.39F, -0.34F, 0.035F, -0.28F, 0.34F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.24F, -0.10F, -0.03F, 0.24F, -0.02F, 0.03F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 2. Physical Ore Charge tumbling in the vortex (active) or resting at sump floor (idle)
        ItemStack ore = be.getClientOreStack();
        if (!ore.isEmpty()) {
            poseStack.pushPose();
            float oreY = active ? (0.98F + Mth.sin(spin * 0.65F) * 0.06F) : 0.72F;
            float orbit = active ? 0.12F : 0.0F;
            poseStack.translate(0.50F + Mth.cos(spin * 0.5F) * orbit, oreY, 0.94F + Mth.sin(spin * 0.5F) * orbit);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(-spin * 0.75F));
                poseStack.mulPose(Axis.XP.rotation(spin * 0.35F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(ore, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 3. Dynamic Swirling Reagent Bath inside octagonal vat + Left Dosing Sight Tank + Active Dosing Stream
        float fill = be.getClientAcidFill();
        float rCol = acid ? 0.80F : 0.26F;
        float gCol = acid ? 0.96F : 0.68F;
        float bCol = acid ? 0.22F : 0.96F;
        if (fill > 0.01F) {
            float wave = active ? (Mth.sin(spin * 0.9F) * 0.025F) : 0.0F;
            float topY = 0.66F + fill * 0.90F + wave;
            var acidVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_ACID_GLASS));
            // Central vat bath
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, acidVc,
                    0.07F, 0.65F, 0.39F, 0.93F, topY, 1.48F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    rCol, gCol, bCol, 0.58F
            );
            // Left reagent dosing sight column liquid fill
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, acidVc,
                    -0.80F, 1.10F, 0.32F, -0.42F, 1.10F + fill * 0.62F, 0.70F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    rCol, gCol, bCol, 0.62F
            );
            // Active vertical reagent dosing pour stream from overhead copper pipe into vat
            if (active) {
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, acidVc,
                        0.05F, topY - 0.04F, 0.48F, 0.13F, 1.56F, 0.56F,
                        LightTexture.FULL_BRIGHT, rCol, gCol, bCol, 0.72F
                );
            }
        }

        // 4. External Diegetic Aerospace OLED Console (front-right lectern: X:21.0..29.4, Y:16.0..21.6, Z:2.0)
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isAgitatorEnabled(), energy, 120L, false);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isAgitatorEnabled(), energy, 120L);
        String telemetry = (acid ? "pH1.4 " : "H2O   ") + Math.round(fill * 100.0F) + "%";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                21.0F, 16.0F, 2.0F, 8.4F, 5.6F, 3.2F, 22.5F,
                "LEACH", badge, badgeCol, telemetry,
                prog, energy, ChemicalLeachingPlantBlockEntity.ENERGY_CAPACITY, acid ? 0xFFA6D628 : 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
