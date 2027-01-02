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
 * Dynamic State-Honest BER for the {@code 2x3x2} Fractional Distillation Refinery:
 * renders 4-stage mechanical assembly, live Crude Oil and RP-1 Fuel levels inside the dual
 * octagonal borosilicate glass distillation chambers, active firebox embers behind the 3D iron
 * reboiler grate, rotating copper cut-off gate-valve handwheel, accumulated Sulfur or Polymer Resin
 * pile inside the hollow discharge hopper, articulated hinged hopper inspection lid driven by
 * {@code IndustrialMenuOpenAnimator}, dynamic 3D I/O port overlays (matched 1:1 to blueprint ports),
 * tilted diegetic OLED telemetry console, and client-side steam/firebox effects.
 */
@Environment(EnvType.CLIENT)
public class RefineryBlockEntityRenderer implements BlockEntityRenderer<RefineryBlockEntity> {
    // Exact 1:1 match with IndustrialMultiblockRegistry#buildRefineryBlueprint():
    //   Port 1: (0,0,0) WEST-front (FLUID_IN)
    //   Port 2: (1,0,0) EAST-front (FLUID_OUT)
    //   Port 3: (1,0,1) EAST-back  (ITEM_OUT)
    //   Port 4: (0,0,1) WEST-back  (ENERGY_IN)
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, 0.8F, -7.2F, 8.0F, 7.2F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.2F, -7.2F, 8.0F, 7.2F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.EAST, 31.2F, -7.2F, 24.0F, 7.2F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.WEST, 0.8F, -7.2F, 24.0F, 7.2F)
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
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;

        boolean active = be.isActiveRefining();
        boolean valveOpen = be.isDistillationEnabled();
        float oilFill = Mth.clamp(be.getClientOilFill(), 0.0F, 1.0F);
        float fuelFill = Mth.clamp(be.getClientFuelFill(), 0.0F, 1.0F);
        int byCount = be.getClientByproductCount();
        long energy = be.getClientEnergySnapshot();
        long minEnergy = Galacticraft.CONFIG.refineryEnergyConsumptionRate();

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitRefinerySamplingVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickRefinery(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // 1. Lower Octagonal Borosilicate Chamber: Crude Oil live fill (strictly empty at 0%)
        //    Tower center: (21.2/16 = 1.325, 16.4/16 = 1.025), inner half-width ~0.38b, Y: 0.16..0.81
        if (oilFill > 0.01F) {
            float topY = 0.16F + oilFill * 0.64F;
            var oilVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, oilVc,
                    0.945F, 0.16F, 0.645F, 1.705F, topY, 1.405F,
                    packedLight, 0.13F, 0.11F, 0.10F, 0.86F
            );
        }

        // 2. Upper Octagonal Borosilicate Chamber: Refined RP-1 Fuel live fill (strictly empty at 0%)
        //    Y: 1.015..1.655
        if (fuelFill > 0.01F) {
            float wave = active ? (Mth.sin(t * 1.4F) * 0.010F) : 0.0F;
            float topY = 1.015F + fuelFill * 0.625F + wave;
            var fuelVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, fuelVc,
                    0.945F, 1.015F, 0.645F, 1.705F, topY, 1.405F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.96F, 0.78F, 0.22F, 0.66F
            );
        }

        // 3. Active Distillation Emissives: Reboiler Firebox Glow + Rising Vapor Bubbles + Top Beacon
        //    (Strictly dark when idle — 100% State-Honest!)
        if (active) {
            float pulse = 0.66F + 0.34F * Mth.sin(t * 2.2F);
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.415F, -0.605F, 0.170F, 0.775F, -0.295F, 0.235F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.52F, 0.14F, 0.78F * pulse
            );

            var amberVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            for (int i = 0; i < 4; i++) {
                float phase = (t * 0.48F + i * 0.25F) % 1.0F;
                float bx = 1.08F + (i % 2) * 0.46F + Mth.sin(t + i * 1.7F) * 0.04F;
                float bz = 0.80F + (i / 2) * 0.42F;
                float by = 0.20F + phase * 1.38F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, amberVc,
                        bx - 0.04F, by, bz - 0.04F, bx + 0.04F, by + 0.08F, bz + 0.04F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.84F, 0.32F, 0.60F * (1.0F - phase * 0.45F)
                );
            }
            // Top pulsing amber status beacon atop distillation tower cap
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, amberVc,
                    1.255F, 1.885F, 0.605F, 1.395F, 1.995F, 0.745F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.78F, 0.22F, 0.74F * pulse
            );
        } else if (valveOpen && energy >= minEnergy) {
            // Subtle steady standby glow on top beacon when powered & enabled
            var standbyVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, standbyVc,
                    1.255F, 1.885F, 0.605F, 1.395F, 1.995F, 0.745F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.20F, 0.24F
            );
        }

        // 4. Physical Rotating 4-Spoke Copper Cut-Off Gate-Valve Handwheel on Front-Left Reboiler Manifold
        //    Centered on valve stem boss (4.4/16 = 0.275, -7.0/16 = -0.4375, Z = 0.052)
        poseStack.pushPose();
        poseStack.translate(0.275F, -0.4375F, 0.052F);
        float valveAngle = (valveOpen ? 0.0F : (Mth.HALF_PI)) + (active ? Mth.sin(t * 1.6F) * 0.06F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(valveAngle));
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.105F, -0.016F, -0.014F, 0.105F, 0.016F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.016F, -0.105F, -0.014F, 0.016F, 0.105F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.105F, 0.085F, -0.014F, 0.105F, 0.108F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.105F, -0.108F, -0.014F, 0.105F, -0.085F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.108F, -0.085F, -0.014F, -0.085F, 0.085F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, 0.085F, -0.085F, -0.014F, 0.108F, 0.085F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var hubVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hubVc, -0.028F, -0.028F, -0.020F, 0.028F, 0.028F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 5. Granular Byproduct Pile inside Hollow Lower Front-Right Hopper Bin (Sulfur / Polymer Resin)
        //    Hopper interior bed: X: 19.0..28.2 (1.1875..1.7625), Y: -10.8 (-0.675), Z: 2.6..9.8 (0.1625..0.6125)
        if (byCount > 0) {
            float pileH = Mth.clamp((float) byCount / 32.0F, 0.14F, 1.0F) * 0.24F;
            boolean polymer = be.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER;
            var pileVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, pileVc,
                    1.21F, -0.672F, 0.185F, 1.74F, -0.672F + pileH, 0.595F,
                    packedLight,
                    polymer ? 0.86F : 0.94F,
                    polymer ? 0.66F : 0.88F,
                    polymer ? 0.40F : 0.24F,
                    1.0F
            );
        }

        // 6. Articulated Hinged Steel Byproduct Hopper Inspection Lid (swings +6 deg -> +78 deg on menu open!)
        //    Hinge pivot centered between twin front copper knuckles: X=23.6/16=1.475, Y=-4.7/16=-0.294, Z=2.1/16=0.131
        poseStack.pushPose();
        poseStack.translate(1.475F, -0.294F, 0.131F);
        poseStack.mulPose(Axis.XP.rotationDegrees(6.0F + 72.0F * openT));
        var lidIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidIron, -0.275F, -0.235F, -0.018F, -0.235F, 0.0F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidIron, 0.235F, -0.235F, -0.018F, 0.275F, 0.0F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidIron, -0.275F, -0.250F, -0.020F, 0.275F, -0.215F, 0.020F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var lidSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidSteel, -0.235F, -0.040F, -0.018F, 0.235F, 0.0F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var lidHandle = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidHandle, -0.090F, -0.242F, -0.036F, 0.090F, -0.220F, -0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var lidGlass = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidGlass, -0.235F, -0.215F, -0.012F, 0.235F, -0.040F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 7. Dynamic 3D I/O Port Faceplates (synchronized with Floor-Plan drawer & live Transfer API)
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 8. Front-Left Tilted Diegetic Aerospace OLED Telemetry Console (matched 1:1 to add_oled_console!)
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, valveOpen, energy, minEnergy, byCount > 0);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, valveOpen, energy, minEnergy);
        String cutTag = be.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER ? "POLY" : "SULF";
        String telemetry = be.getBoilerTempC() + "C " + cutTag;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                3.0F, 3.6F, 1.6F, 8.0F, 5.2F, 2.8F, 22.5F,
                "REFIN", badge, badgeCol, telemetry,
                fuelFill, energy, Galacticraft.CONFIG.machineEnergyStorageSize(), 0xFFF5A623
        );

        poseStack.popPose();
    }
}
