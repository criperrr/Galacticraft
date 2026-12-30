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
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, net.minecraft.core.Direction.WEST, -15.3F, -7.4F, 8.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, net.minecraft.core.Direction.WEST, -15.3F, -7.4F, 24.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, net.minecraft.core.Direction.EAST, 31.3F, -7.4F, 8.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, net.minecraft.core.Direction.EAST, 31.3F, -7.4F, 24.0F, 8.0F)
    };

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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_ACID_GLASS,
                    -1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F);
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

        // 1. Tall 2-stage 4-Blade Crossed Spinning Steel Agitator Impeller inside 2x3x2 cylindrical vat (center X=0.97, Z=1.00)
        poseStack.pushPose();
        poseStack.translate(0.97F, 0.62F, 1.00F);
        if (active) {
            poseStack.mulPose(Axis.YP.rotation(spin));
        }
        var steelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        // Main vertical drive shaft & upper flange collar descending from top gearbox
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.05F, -0.66F, -0.05F, 0.05F, 0.78F, 0.05F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.10F, 0.28F, -0.10F, 0.10F, 0.38F, 0.10F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        // Crossed 4-vane turbine blades (lower + upper mixing stages)
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.46F, -0.52F, -0.04F, 0.46F, -0.38F, 0.04F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.04F, -0.52F, -0.46F, 0.04F, -0.38F, 0.46F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.36F, -0.02F, -0.035F, 0.36F, 0.08F, 0.035F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, steelVc, -0.035F, -0.02F, -0.36F, 0.035F, 0.08F, 0.36F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 2. Physical Ore Charge tumbling in the vortex (active) or resting at sump floor (idle)
        ItemStack ore = be.getClientOreStack();
        if (!ore.isEmpty()) {
            poseStack.pushPose();
            float oreY = active ? (0.42F + Mth.sin(spin * 0.65F) * 0.10F) : 0.04F;
            float orbit = active ? 0.22F : 0.0F;
            poseStack.translate(0.97F + Mth.cos(spin * 0.5F) * orbit, oreY, 1.00F + Mth.sin(spin * 0.5F) * orbit);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(-spin * 0.75F));
                poseStack.mulPose(Axis.XP.rotation(spin * 0.35F));
            } else {
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            poseStack.scale(0.46F, 0.46F, 0.46F);
            this.itemRenderer.renderStatic(ore, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 3. Dynamic Swirling Reagent Bath inside tall cylindrical vat + Left Dosing Sight Column + Active Pour Stream
        float fill = be.getClientAcidFill();
        float rCol = acid ? 0.80F : 0.26F;
        float gCol = acid ? 0.96F : 0.68F;
        float bCol = acid ? 0.22F : 0.96F;
        if (fill > 0.01F) {
            float wave = active ? (Mth.sin(spin * 0.9F) * 0.03F) : 0.0F;
            float topY = -0.08F + fill * 1.24F + wave;
            var acidVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_ACID_GLASS));
            // Central tall vat bath
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, acidVc,
                    0.34F, -0.10F, 0.38F, 1.60F, topY, 1.62F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    rCol, gCol, bCol, 0.56F
            );
            // Left reagent dosing sight-glass column liquid fill (X:-0.71..-0.34, Y:0.15..1.26, Z:0.42..0.77)
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, acidVc,
                    -0.70F, 0.15F, 0.42F, -0.35F, 0.15F + fill * 1.10F, 0.77F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    rCol, gCol, bCol, 0.62F
            );
            // Active vertical reagent dosing pour stream from overhead copper bridge into vat
            if (active) {
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, acidVc,
                        0.52F, topY - 0.04F, 0.55F, 0.60F, 1.36F, 0.63F,
                        LightTexture.FULL_BRIGHT, rCol, gCol, bCol, 0.72F
                );
            }
        }

        // 4. Dynamic discrete 3D I/O port overlays
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 5. External Diegetic Aerospace OLED Console (left dosing tower front: X:-13.8..-5.6, Y:-4.4..1.0, Z:0.4)
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isAgitatorEnabled(), energy, 120L, false);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isAgitatorEnabled(), energy, 120L);
        String telemetry = (acid ? "pH1.4 " : "H2O   ") + Math.round(fill * 100.0F) + "%";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                -13.8F, -4.4F, 0.4F, 8.2F, 5.4F, 3.0F, 22.5F,
                "LEACH", badge, badgeCol, telemetry,
                prog, energy, ChemicalLeachingPlantBlockEntity.ENERGY_CAPACITY, acid ? 0xFFA6D628 : 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
