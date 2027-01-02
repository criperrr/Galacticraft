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
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.content.block.entity.machine.RefineryBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;

/**
 * Dynamic BER for the {@code 2x3x2} Fractional Distillation Refinery:
 * renders 4-stage mechanical assembly, live Crude Oil and RP-1 Fuel levels inside the borosilicate
 * glass distillation column, rising active vapor bubbles, accumulated Sulfur or Polymer Resin pile
 * in the lower byproduct tray, dynamic 3D I/O port overlays, and the front OLED telemetry console.
 */
@Environment(EnvType.CLIENT)
public class RefineryBlockEntityRenderer implements BlockEntityRenderer<RefineryBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, 0.2F, -6.5F, 8.0F, 7.4F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.WEST, 0.2F, -6.5F, 24.0F, 7.4F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.EAST, 31.8F, -6.5F, 8.0F, 7.4F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.EAST, 31.8F, -6.5F, 24.0F, 7.4F)
    };

    private final Font font;

    public RefineryBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull RefineryBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull RefineryBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight,
                    IndustrialMultiblockRenderHelper.TEX_COPPER,
                    0.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;

        boolean active = be.isActiveRefining();
        float oilFill = Mth.clamp(be.getClientOilFill(), 0.0F, 1.0F);
        float fuelFill = Mth.clamp(be.getClientFuelFill(), 0.0F, 1.0F);
        int byCount = be.getClientByproductCount();
        long energy = be.getClientEnergySnapshot();

        // 1. Lower Borosilicate Column: Crude Oil live fill (strictly empty when 0%)
        if (oilFill > 0.01F) {
            float topY = 0.22F + oilFill * 0.60F;
            var fluidVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, fluidVc,
                    0.89F, 0.22F, 0.56F, 1.76F, topY, 1.44F,
                    packedLight, 0.14F, 0.12F, 0.11F, 0.84F
            );
        }

        // 2. Upper Borosilicate Column: Refined RP-1 Fuel live fill (strictly empty when 0%)
        if (fuelFill > 0.01F) {
            float wave = active ? (Mth.sin(t * 1.4F) * 0.012F) : 0.0F;
            float topY = 0.96F + fuelFill * 0.63F + wave;
            var fuelVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, fuelVc,
                    0.89F, 0.96F, 0.56F, 1.76F, topY, 1.44F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.96F, 0.78F, 0.22F, 0.68F
            );
        }

        // 3. Rising Active Distillation Vapor Bubbles (strictly when actively refining)
        if (active) {
            var bubbleVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            for (int i = 0; i < 3; i++) {
                float phase = (t * 0.45F + i * 0.33F) % 1.0F;
                float bx = 1.06F + i * 0.26F;
                float bz = 0.76F + (i % 2) * 0.36F;
                float by = 0.28F + phase * 1.24F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, bubbleVc,
                        bx - 0.045F, by, bz - 0.045F, bx + 0.045F, by + 0.09F, bz + 0.045F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.85F, 0.35F, 0.62F * (1.0F - phase * 0.5F)
                );
            }
        }

        // 4. Granular Byproduct Pile inside Lower Front-Right Hopper Tray (Sulfur / Polymer Resin)
        if (byCount > 0) {
            float pileH = Mth.clamp((float) byCount / 32.0F, 0.12F, 1.0F) * 0.26F;
            boolean polymer = be.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER;
            var pileVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, pileVc,
                    1.12F, -0.58F, 0.22F, 1.72F, -0.58F + pileH, 0.62F,
                    packedLight,
                    polymer ? 0.86F : 0.94F,
                    polymer ? 0.66F : 0.88F,
                    polymer ? 0.40F : 0.24F,
                    1.0F
            );
        }

        // 5. Dynamic 3D I/O Port Faceplates
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 6. Front Diegetic Aerospace OLED Telemetry Panel
        long minEnergy = Galacticraft.CONFIG.refineryEnergyConsumptionRate();
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isDistillationEnabled(), energy, minEnergy, byCount > 0);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isDistillationEnabled(), energy, minEnergy);
        String cutTag = be.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER ? "POLY" : "SULF";
        String telemetry = be.getBoilerTempC() + "C " + cutTag;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                2.8F, 3.0F, 0.65F, 7.6F, 7.2F, 0.0F, 0.0F,
                "REFIN", badge, badgeCol, telemetry,
                fuelFill, energy, Galacticraft.CONFIG.machineEnergyStorageSize(), 0xFFF5A623
        );

        poseStack.popPose();
    }
}
