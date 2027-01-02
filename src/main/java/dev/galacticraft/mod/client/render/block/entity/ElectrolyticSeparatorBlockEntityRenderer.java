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
import dev.galacticraft.machinelib.api.util.BlockFace;
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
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
 * Dynamic State-Honest BER for the redesigned {@code 2x1x1} Industrial PEM Electrolyzer Skid:
 * <ul>
 *   <li><b>Left Electrical Zone (FOOT):</b> angled diegetic OLED telemetry console, rotating analog
 *       rectifier ammeter needle ({@code 0A -> 240A}), toggling DC circuit breaker lever, hinged
 *       breaker service door driven by {@code IndustrialMenuOpenAnimator}, clean active/standby
 *       beacon LED, and spinning recessed rear cooling fan impeller.</li>
 *   <li><b>Center Electrochemical Zone:</b> sequential traveling cyan DC current pulse sweeping
 *       across all 5 clamped PEM bipolar plates when {@code amps > 0}.</li>
 *   <li><b>Right Gas Separation Zone (HEAD):</b> 100% opaque, vivid animated real {@code BLOCK_ATLAS}
 *       fluids (Cobalt Water + Ice-Cyan H2 in the larger H2 column, Cryo Sky-Blue O2 in the O2
 *       column, and Heavy-Water Violet D2 in the center-front micro sight-tube) visible behind the
 *       front/back borosilicate sight-glass windows, paired with buoyant orange-banded magnetic
 *       level floats and stoichiometric {@code 2:1} rising H2/O2 effervescence bubbles.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorBlockEntityRenderer implements BlockEntityRenderer<ElectrolyticSeparatorBlockEntity> {
    // 6 dense H2 cathode bubble streams (left column cx=1.3625) vs 3 O2 anode streams (right column cx=1.7375)
    private static final float[] H2_BUBBLE_X = {1.265F, 1.305F, 1.345F, 1.385F, 1.425F, 1.460F};
    private static final float[] O2_BUBBLE_X = {1.665F, 1.738F, 1.810F};
    // 5 inter-plate gaps along the clamped horizontal PEM bipolar stack (world X=12.0..16.0 px)
    private static final float[] BIPOLAR_PULSE_X = {0.750F, 0.8125F, 0.875F, 0.9375F, 1.000F};

    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_LEFT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, 0.8F, 7.8F, 9.2F, 5.4F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_RIGHT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.2F, 7.8F, 8.0F, 5.4F);

    private final Font font;

    public ElectrolyticSeparatorBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull ElectrolyticSeparatorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(
            @NotNull ElectrolyticSeparatorBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        poseStack.pushPose();
        IndustrialMultiblockRenderHelper.applyFacingTransform(poseStack, be.getSubZoneFacing());

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float t = ((gameTime % 24000L) + partialTick) * 0.22F;

        boolean active = be.getElectrodeAmps() > 0;
        boolean enabled = be.isCurrentEnabled();
        float waterFill = Mth.clamp(be.getClientWaterFill(), 0.0F, 1.0F);
        float h2Fill = Mth.clamp(be.getClientH2Fill(), 0.0F, 1.0F);
        float o2Fill = Mth.clamp(be.getClientO2Fill(), 0.0F, 1.0F);
        float d2Fill = Mth.clamp(be.getClientD2Fill(), 0.0F, 1.0F);
        long energy = be.getClientEnergySnapshot();
        float ampRatio = Mth.clamp((float) be.getElectrodeAmps() / (float) ElectrolyticSeparatorBlockEntity.OPERATING_AMPS, 0.0F, 1.0F);

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitElectrolyzerVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickElectrolyticSeparator(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // 1. RIGHT ZONE — Twin Vertical Stainless Separator Pressure Columns (100% Opaque Real Animated BLOCK_ATLAS Fluids!)
        //    H2 Cathode Column (HEAD cx=5.8 -> world 1.3625, cz=0.500, sight window Y=0.295..0.785)
        float h2FloatY = 0.305F;
        float o2FloatY = 0.305F;
        if (waterFill > 0.01F) {
            float wave = active ? (Mth.sin(t * 2.2F) * 0.007F) : 0.0F;
            float waterTop = Mth.clamp(0.295F + waterFill * 0.475F + wave, 0.315F, 0.775F);
            h2FloatY = Mth.clamp(waterTop - 0.012F, 0.305F, 0.745F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_WATER,
                    1.246F, 0.295F, 0.362F, 1.479F, waterTop, 0.638F,
                    packedLight, 0.20F, 0.56F, 0.98F
            );
        }
        if (h2Fill > 0.01F) {
            float h2Bottom = Math.min(0.680F, 0.295F + waterFill * 0.350F);
            float h2Top = Math.min(0.782F, h2Bottom + h2Fill * (0.782F - h2Bottom));
            if (h2Top > h2Bottom + 0.014F) {
                if (waterFill <= 0.01F) {
                    h2FloatY = Mth.clamp(h2Top - 0.012F, 0.305F, 0.745F);
                }
                IndustrialMultiblockRenderHelper.drawFluidBox(
                        poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_HYDROGEN,
                        1.250F, h2Bottom, 0.366F, 1.475F, h2Top, 0.634F,
                        active ? LightTexture.FULL_BRIGHT : packedLight,
                        0.88F, 0.97F, 1.00F
                );
            }
        }
        //    O2 Anode Column (HEAD cx=11.8 -> world 1.7375, cz=0.500, sight window Y=0.295..0.785)
        if (o2Fill > 0.01F) {
            float wave = active ? (Mth.sin(t * 2.0F + 1.4F) * 0.007F) : 0.0F;
            float o2Top = Mth.clamp(0.295F + o2Fill * 0.475F + wave, 0.315F, 0.775F);
            o2FloatY = Mth.clamp(o2Top - 0.012F, 0.305F, 0.745F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_OXYGEN,
                    1.640F, 0.295F, 0.382F, 1.835F, o2Top, 0.618F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.36F, 0.84F, 1.00F
            );
        }
        //    Front-Center Deuterium (D2) Heavy-Water Micro Sight-Tube (world X=1.530..1.582, Y=0.330..0.735, Z=0.244..0.294)
        if (d2Fill > 0.01F) {
            float d2Top = Mth.clamp(0.330F + d2Fill * 0.400F, 0.350F, 0.732F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_HYDROGEN,
                    1.532F, 0.330F, 0.246F, 1.580F, d2Top, 0.292F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.68F, 0.32F, 1.00F
            );
        }

        // 1b. High-Contrast Orange-Banded Magnetic Level Float Indicators inside Both Sight-Glass Gauges
        renderSightFloat(poseStack, buffer, 1.3625F, h2FloatY, 0.112F, 0.342F, 0.658F, packedLight);
        renderSightFloat(poseStack, buffer, 1.7375F, o2FloatY, 0.092F, 0.362F, 0.638F, packedLight);

        // 2. ACTIVE ELECTROLYSIS: 2:1 Stoichiometric Gas Effervescence + D2 Micro-Bubbles + 5-Plate Sequential Bipolar Pulse
        //    (Strictly dark & stationary at 0A — 100% State-Honest!)
        if (active) {
            var glowVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            // 6 dense rising H2 cathode micro-bubble streams (2x oxygen volume!)
            for (int i = 0; i < 6; i++) {
                float p = (t * 0.70F + i * 0.167F) % 1.0F;
                float by = 0.315F + p * 0.440F;
                float lx = H2_BUBBLE_X[i] + Mth.sin(t * 2.8F + i * 1.3F) * 0.010F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        lx - 0.013F, by, 0.338F, lx + 0.013F, by + 0.028F, 0.362F,
                        LightTexture.FULL_BRIGHT, 0.90F, 0.98F, 1.00F, 0.88F * (1.0F - p * 0.30F)
                );
            }
            // 3 O2 anode micro-bubble streams (exact 2:1 stoichiometry!)
            for (int i = 0; i < 3; i++) {
                float p = (t * 0.54F + i * 0.333F) % 1.0F;
                float by = 0.315F + p * 0.440F;
                float rx = O2_BUBBLE_X[i] + Mth.sin(t * 2.2F + i * 2.1F) * 0.009F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        rx - 0.014F, by, 0.358F, rx + 0.014F, by + 0.030F, 0.382F,
                        LightTexture.FULL_BRIGHT, 0.42F, 0.90F, 1.00F, 0.84F * (1.0F - p * 0.30F)
                );
            }
            // 2 violet-cyan Deuterium (D2) micro-bubbles rising inside center-front sight-tube
            for (int i = 0; i < 2; i++) {
                float p = (t * 0.46F + i * 0.50F) % 1.0F;
                float dy = 0.345F + p * 0.365F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        1.544F, dy, 0.236F, 1.568F, dy + 0.024F, 0.260F,
                        LightTexture.FULL_BRIGHT, 0.82F, 0.58F, 1.00F, 0.92F
                );
            }

            // Sequential traveling DC current pulse sweeping across all 5 clamped PEM bipolar plate gaps
            for (int k = 0; k < 5; k++) {
                float wave = 0.5F + 0.5F * Mth.sin(t * 4.8F - k * 1.15F);
                float alpha = (0.16F + 0.74F * wave * wave) * Math.max(0.35F, ampRatio);
                float px = BIPOLAR_PULSE_X[k];
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        px - 0.009F, 0.318F, 0.256F, px + 0.009F, 0.770F, 0.744F,
                        LightTexture.FULL_BRIGHT, 0.22F, 0.92F, 1.00F, alpha
                );
            }

            // Clean emerald active status LED on upper-right of Left Rectifier Cabinet (X=6.2..9.0, Y=12.4..13.6)
            float pulse = 0.74F + 0.26F * Mth.sin(t * 2.4F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, glowVc,
                    0.396F, 0.782F, 0.060F, 0.556F, 0.842F, 0.084F,
                    LightTexture.FULL_BRIGHT, 0.20F, 0.98F, 0.60F, 0.90F * pulse
            );
        } else if (enabled && energy >= ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION) {
            var standbyVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, standbyVc,
                    0.396F, 0.782F, 0.060F, 0.556F, 0.842F, 0.084F,
                    LightTexture.FULL_BRIGHT, 1.00F, 0.76F, 0.18F, 0.36F
            );
        }

        // 3. LEFT ELECTRICAL ZONE — Analog Ammeter Needle (0A -> 240A, centered at X=7.6/16=0.475, Y=10.3/16=0.644, Z=0.074)
        poseStack.pushPose();
        poseStack.translate(0.475F, 0.644F, 0.074F);
        float ammeterDeg = -115.0F + ampRatio * 230.0F + (active ? Mth.sin(t * 6.0F) * 2.8F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(ammeterDeg));
        var needleVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, needleVc,
                -0.008F, -0.010F, -0.006F, 0.008F, 0.072F, 0.006F,
                packedLight, 0.92F, 0.16F, 0.12F, 1.0F
        );
        var pinVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, pinVc,
                -0.015F, -0.015F, -0.009F, 0.015F, 0.015F, 0.008F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();

        // 3b. Spinning Rear Recessed DC Rectifier Cooling Fan Impeller (X=5.6/16=0.350, Y=11.0/16=0.6875, Z=13.6/16=0.850)
        poseStack.pushPose();
        poseStack.translate(0.350F, 0.6875F, 0.850F);
        float fanAngle = active ? (((gameTime % 24000L) + partialTick) * 0.55F) : 0.40F;
        poseStack.mulPose(Axis.ZP.rotation(fanAngle));
        var fanSteelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.145F, -0.022F, -0.014F, 0.145F, 0.022F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.022F, -0.145F, -0.014F, 0.022F, 0.145F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var fanHubVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanHubVc, -0.036F, -0.036F, -0.020F, 0.036F, 0.036F, 0.020F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 3c. Physical Toggling DC Circuit Breaker Lever (X=3.6/16=0.225, Y=11.1/16=0.694, Z=0.072)
        poseStack.pushPose();
        poseStack.translate(0.225F, 0.694F, 0.072F);
        poseStack.mulPose(Axis.XP.rotationDegrees(enabled ? -32.0F : 32.0F));
        var leverSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverSteel, -0.016F, -0.016F, -0.068F, 0.016F, 0.016F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var leverGrip = buffer.getBuffer(RenderType.entitySolid(enabled ? IndustrialMultiblockRenderHelper.TEX_COPPER : IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverGrip, -0.044F, -0.024F, -0.090F, 0.044F, 0.024F, -0.056F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 3d. Realistic Articulated Hinged Steel Breaker Service Door (swings OUTWARD toward -Z around Y on left hinge!)
        //     Hinge pivot anchored to left copper knuckles: X=1.7/16=0.106, Y=11.1/16=0.694, Z=1.1/16=0.069
        poseStack.pushPose();
        poseStack.translate(0.106F, 0.694F, 0.069F);
        poseStack.mulPose(Axis.YP.rotationDegrees(105.0F * openT));
        var doorIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, -0.165F, -0.014F, 0.026F, 0.165F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.214F, -0.165F, -0.014F, 0.240F, 0.165F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, 0.140F, -0.014F, 0.240F, 0.165F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, -0.165F, -0.014F, 0.240F, -0.140F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var doorHandle = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorHandle, 0.206F, -0.045F, -0.028F, 0.232F, 0.045F, -0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 4. Dynamic 3D I/O Port Faceplates reading live MachineLib IOConfig faces
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            var io = be.getIOConfig();
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_LEFT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.LEFT)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_RIGHT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.RIGHT)), packedLight);
        }

        // 5. Left Rectifier Cabinet Tilted Diegetic OLED Telemetry Console (matched 1:1 to add_oled_console: 1.8, 3.3, 1.4, 7.8x4.2x2.6)
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION, h2Fill > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION);
        String phase = be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS ? "GAS" : "LIQ";
        String telemetry = be.getElectrodeAmps() + "A " + phase;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                1.8F, 3.3F, 1.4F, 7.8F, 4.2F, 2.6F, 22.5F,
                "PEM", badge, badgeCol, telemetry,
                prog, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CAPACITY, 0xFF38D9F5
        );

        poseStack.popPose();
    }

    private static void renderSightFloat(
            PoseStack poseStack,
            MultiBufferSource buffer,
            float cx, float cy,
            float halfW,
            float zFront, float zBack,
            int packedLight
    ) {
        var vc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
        // High-contrast white float bar + vivid safety-orange magnetic index band visible on both front & back sight glasses
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW, cy, zFront, cx + halfW, cy + 0.036F, zFront + 0.022F, packedLight, 0.98F, 0.98F, 1.00F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW - 0.004F, cy + 0.009F, zFront - 0.004F, cx + halfW + 0.004F, cy + 0.027F, zFront + 0.022F, packedLight, 0.98F, 0.40F, 0.08F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW, cy, zBack - 0.022F, cx + halfW, cy + 0.036F, zBack, packedLight, 0.98F, 0.98F, 1.00F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW - 0.004F, cy + 0.009F, zBack - 0.022F, cx + halfW + 0.004F, cy + 0.027F, zBack + 0.004F, packedLight, 0.98F, 0.40F, 0.08F, 1.0F);
    }
}
