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
 * renders 4-stage mechanical assembly, live Crude Oil and clean golden RP-1 Fuel levels with
 * rippling menisci inside the dual octagonal borosilicate glass distillation chambers, oscillating
 * bubble-cap tray valves &amp; cascading downcomer reflux droplets, 3-layer pulsing firebox flames
 * visible behind the 3D steel reboiler grate, rotating analog boiler temperature gauge needle
 * ({@code 20C -> 380C}), spinning front air-cooled reflux condenser impeller fan, rotating copper
 * cut-off gate-valve handwheel, rotating byproduct hopper discharge auger screw under accumulated
 * Sulfur/Polymer Resin pile, articulated hinged inspection lid via {@code IndustrialMenuOpenAnimator},
 * dynamic 3D I/O port overlays, tilted diegetic OLED telemetry console, and client-side effects.
 */
@Environment(EnvType.CLIENT)
public class RefineryBlockEntityRenderer implements BlockEntityRenderer<RefineryBlockEntity> {
    // Bubble-cap valve tray offsets around column center (1.325, 1.025) — framed directly in front/back glass sightlines
    private static final float[] BUBBLE_CAP_DX = {-0.145F, 0.145F, -0.145F, 0.145F};
    private static final float[] BUBBLE_CAP_DZ = {-0.225F, -0.225F, 0.225F, 0.225F};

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

        // 1. Lower Octagonal Borosilicate Chamber: Opaque Animated Crude Oil live fill (strictly empty at 0%)
        //    Uses real BLOCK_ATLAS crude_oil_still sprite in entitySolid -> unmistakable glossy black petroleum behind glass!
        //    Tower center: (21.2/16 = 1.325, 16.4/16 = 1.025), inner half-width ~0.38b, Y: 0.16..0.81
        if (oilFill > 0.01F) {
            float oilWave = active ? (Mth.sin(t * 1.9F) * 0.008F) : 0.0F;
            float topY = Mth.clamp(0.16F + oilFill * 0.64F + oilWave, 0.180F, 0.805F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_CRUDE_OIL,
                    0.945F, 0.16F, 0.645F, 1.705F, topY, 1.405F,
                    packedLight, 1.0F, 1.0F, 1.0F
            );
            // Warm dark-hydrocarbon surface meniscus rim so the oil level reads sharply at a glance
            var oilRimVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, oilRimVc,
                    0.942F, Math.max(0.162F, topY - 0.020F), 0.642F, 1.708F, topY + 0.004F, 1.408F,
                    packedLight, 0.24F, 0.19F, 0.15F, 1.0F
            );
        }

        // 2. Upper Octagonal Borosilicate Chamber: Opaque Animated Golden RP-1 Fuel live fill (zero stripes, zero wash-out!)
        //    Uses real BLOCK_ATLAS fuel_still sprite in entitySolid -> unmistakable rich aviation-kerosene gold!
        //    Y: 1.015..1.655
        if (fuelFill > 0.01F) {
            float wave = active ? (Mth.sin(t * 1.6F) * 0.010F) : 0.0F;
            float topY = Mth.clamp(1.015F + fuelFill * 0.625F + wave, 1.035F, 1.650F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_RP1_FUEL,
                    0.945F, 1.015F, 0.645F, 1.705F, topY, 1.405F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    1.0F, 0.96F, 0.88F
            );
            // Crisp bright golden meniscus collar on top of the RP-1 column
            var fuelRimVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, fuelRimVc,
                    0.942F, Math.max(1.018F, topY - 0.020F), 0.642F, 1.708F, topY + 0.006F, 1.408F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    1.00F, 0.86F, 0.26F, 1.0F
            );
        }

        // 2b. Oscillating Bubble-Cap Tray Valves on Lower (Y=0.500) & Upper (Y=1.3625) Sieve Trays
        //     Physically seated when idle; chattering/lifting out-of-phase under rising vapor pressure when active!
        var capCopperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        for (int tray = 0; tray < 2; tray++) {
            float baseTrayY = tray == 0 ? 0.500F : 1.3625F;
            for (int c = 0; c < 4; c++) {
                float lift = active
                        ? (0.010F + 0.042F * (0.5F + 0.5F * Mth.sin(t * 4.4F + c * 1.57F + tray * 0.9F)))
                        : 0.0F;
                float cx = 1.325F + BUBBLE_CAP_DX[c];
                float cz = 1.025F + BUBBLE_CAP_DZ[c];
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, capCopperVc,
                        cx - 0.056F, baseTrayY + lift, cz - 0.056F,
                        cx + 0.056F, baseTrayY + 0.048F + lift, cz + 0.056F,
                        packedLight, 1.0F, 1.0F, 1.0F, 1.0F
                );
            }
        }

        // 3. Active Distillation Emissives: 3-Layer Hollow Reboiler Firebox Flames + Downcomer Reflux + Vapor Bubbles + Beacon
        //    (Strictly dark when idle — 100% State-Honest!)
        float heatRatio = Mth.clamp((be.getBoilerTempC() - 20.0F) / 360.0F, 0.0F, 1.0F);
        if (active) {
            float pulse = 0.72F + 0.28F * Mth.sin(t * 2.6F);
            float flameScale = 0.45F + 0.55F * Math.max(0.30F, heatRatio);
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            // Layer 1: Rear refractory hearth ember bed (Z=3.35..3.92 px = 0.209..0.245 b, directly visible through 3D grate!)
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.418F, -0.608F, 0.208F, 0.770F, -0.520F, 0.246F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.40F, 0.08F, 0.92F * pulse
            );
            // Layer 2: Three oscillating mid-flame tongues centered behind the open grate gaps (Z=2.92..3.52 px)
            for (int f = 0; f < 3; f++) {
                float fx = 0.456F + f * 0.138F;
                float flick = 0.5F + 0.5F * Mth.sin(t * 4.8F + f * 2.1F);
                float h = (0.14F + 0.13F * flick) * flameScale;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, moltenVc,
                        fx - 0.048F, -0.602F, 0.182F, fx + 0.048F, -0.602F + h, 0.220F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.62F, 0.14F, 0.88F
                );
            }
            // Layer 3: Inner incandescent yellow-white burner cores + clean golden vapor bubbles & downcomer reflux (neutral TEX_CONCRETE — pure warm gold!)
            var cleanGlowVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            for (int c = 0; c < 2; c++) {
                float cx = 0.524F + c * 0.138F;
                float flick = 0.5F + 0.5F * Mth.sin(t * 6.4F + c * 3.1F);
                float h = (0.09F + 0.08F * flick) * flameScale;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, cleanGlowVc,
                        cx - 0.032F, -0.600F, 0.168F, cx + 0.032F, -0.600F + h, 0.198F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.94F, 0.56F, 0.90F
                );
            }

            // Rising distillation vapor bubbles in both clear glass chambers
            for (int i = 0; i < 4; i++) {
                float phase = (t * 0.52F + i * 0.25F) % 1.0F;
                float bx = 1.12F + (i % 2) * 0.40F + Mth.sin(t * 1.4F + i * 1.7F) * 0.035F;
                float bz = 0.76F + (i / 2) * 0.46F;
                float by = 0.20F + phase * 1.38F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, cleanGlowVc,
                        bx - 0.036F, by, bz - 0.036F, bx + 0.036F, by + 0.070F, bz + 0.036F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.80F, 0.20F, 0.76F * (1.0F - phase * 0.35F)
                );
            }

            // Cascading reflux condensate droplets falling along internal front copper downcomer (X=1.081, Z=0.806)
            for (int d = 0; d < 4; d++) {
                float dropPhase = (t * 0.68F + d * 0.25F) % 1.0F;
                boolean upperDrop = (d % 2) == 0;
                float dy = upperDrop ? (1.60F - dropPhase * 0.54F) : (0.78F - dropPhase * 0.54F);
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, cleanGlowVc,
                        1.052F, dy - 0.038F, 0.758F, 1.110F, dy + 0.018F, 0.814F,
                        LightTexture.FULL_BRIGHT, 1.0F, 0.78F, 0.18F, 0.86F
                );
            }

            // Top pulsing clean golden-amber status beacon atop distillation tower cap
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, cleanGlowVc,
                    1.255F, 1.885F, 0.605F, 1.395F, 1.995F, 0.745F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.76F, 0.16F, 0.84F * pulse
            );
        } else if (valveOpen && energy >= minEnergy) {
            // Subtle steady standby glow on top beacon when powered & enabled (neutral texture, zero stripes)
            var standbyVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, standbyVc,
                    1.255F, 1.885F, 0.605F, 1.395F, 1.995F, 0.745F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.16F, 0.30F
            );
        }

        // 3b. Analog Boiler Temperature Gauge Needle (20C -> 380C, mounted right of firebox at 15.1/16, -7.1/16, 1.82/16)
        poseStack.pushPose();
        poseStack.translate(0.94375F, -0.44375F, 0.114F);
        float gaugeDeg = -125.0F + heatRatio * 250.0F + (active ? Mth.sin(t * 5.2F) * 2.5F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(gaugeDeg));
        var needleVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, needleVc,
                -0.009F, -0.012F, -0.007F, 0.009F, 0.066F, 0.007F,
                packedLight, 0.92F, 0.16F, 0.12F, 1.0F
        );
        var pinVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, pinVc,
                -0.016F, -0.016F, -0.011F, 0.016F, 0.016F, 0.009F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();

        // 3c. Spinning Air-Cooled Overhead Reflux Condenser Impeller Fan (cx=7.2/16, cy=19.8/16, Z=13.55/16)
        poseStack.pushPose();
        poseStack.translate(0.450F, 1.2375F, 0.847F);
        float fanAngle = active ? (((gameTime % 24000L) + partialTick) * 0.42F) : 0.35F;
        poseStack.mulPose(Axis.ZP.rotation(fanAngle));
        var fanSteelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.165F, -0.024F, -0.014F, 0.165F, 0.024F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.024F, -0.165F, -0.014F, 0.024F, 0.165F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var fanHubVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanHubVc, -0.042F, -0.042F, -0.024F, 0.042F, 0.042F, 0.020F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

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

        // 5. Rotating Helical Discharge Auger Screw + Granular Byproduct Pile inside Hollow Hopper Bin
        //    Hopper interior bed: X: 19.0..28.2 (1.1875..1.7625), Y: -10.8 (-0.675), Z: 2.4..9.8 (0.150..0.6125)
        poseStack.pushPose();
        poseStack.translate(1.475F, -0.588F, 0.288F);
        float augerAngle = active ? (((gameTime % 24000L) + partialTick) * 0.28F) : 0.0F;
        poseStack.mulPose(Axis.XP.rotation(augerAngle));
        var augerShaftVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_ROLLER));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, augerShaftVc,
                -0.258F, -0.022F, -0.022F, 0.258F, 0.022F, 0.022F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        var augerFlightVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        for (int s = 0; s < 5; s++) {
            float sx = -0.20F + s * 0.10F;
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(s * 45.0F));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, augerFlightVc,
                    sx - 0.016F, -0.064F, -0.018F, sx + 0.016F, 0.064F, 0.018F,
                    packedLight, 1.0F, 1.0F, 1.0F, 1.0F
            );
            poseStack.popPose();
        }
        poseStack.popPose();

        if (byCount > 0) {
            float pileH = Mth.clamp((float) byCount / 32.0F, 0.14F, 1.0F) * 0.22F;
            boolean polymer = be.getByproductMode() == RefineryBlockEntity.BYPRODUCT_POLYMER;
            var pileVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, pileVc,
                    1.21F, -0.668F, 0.355F, 1.74F, -0.668F + pileH, 0.598F,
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
