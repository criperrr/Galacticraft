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
 * Dynamic State-Honest BER for the {@code 2x1x1} Industrial PEM Electrolyzer Skid matching the
 * {@code ElectrolyticSeparatorScreen} 4-container Left-to-Right order 1:1 (when facing the machine
 * from the front {@code -Z}):
 * <ol>
 *   <li><b>Tube #1 (Player Far-Left, HEAD {@code cx=1.7875}):</b> Dedicated opaque Cobalt Water
 *       ({@code H2O}) feed column with magnetic level float.</li>
 *   <li><b>Center (HEAD {@code X=1.00..1.62}):</b> DC Power Rectifier (angled OLED console, analog
 *       ammeter {@code 0A -> 240A}, toggling DC breaker lever, hinged steel service door, clean LED,
 *       spinning rear recessed cooling fan) + 4-plate clamped PEM Bipolar Cell Stack with sequential
 *       traveling cyan DC current pulses.</li>
 *   <li><b>Tube #2 (Player Right-1, FOOT {@code cx=0.775}):</b> Dedicated opaque Ice-Cyan Hydrogen
 *       ({@code H2/LH2}) column (widest output tube) with magnetic float &amp; 6 dense bubble streams.</li>
 *   <li><b>Tube #3 (Player Right-2, FOOT {@code cx=0.475}):</b> Dedicated opaque Sky-Blue Oxygen
 *       ({@code O2/LOX}) column with magnetic float &amp; 3 bubble streams ({@code 2:1} stoichiometry).</li>
 *   <li><b>Tube #4 (Player Far-Right, FOOT {@code cx=0.21875}):</b> Dedicated opaque Heavy-Water
 *       Violet Deuterium ({@code D2}) column with magnetic float &amp; 2 micro-bubble streams.</li>
 * </ol>
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorBlockEntityRenderer implements BlockEntityRenderer<ElectrolyticSeparatorBlockEntity> {
    // 6 dense H2 bubble streams (Tube #2 cx=0.775) vs 3 O2 streams (Tube #3 cx=0.475) vs 2 D2 streams (Tube #4 cx=0.219)
    private static final float[] H2_BUBBLE_X = {0.706F, 0.734F, 0.761F, 0.789F, 0.816F, 0.844F};
    private static final float[] O2_BUBBLE_X = {0.428F, 0.475F, 0.522F};
    private static final float[] D2_BUBBLE_X = {0.194F, 0.244F};
    // 4 inter-plate gaps along the clamped horizontal PEM bipolar stack (HEAD X=0.05..3.3 -> world 1.00..1.21)
    private static final float[] BIPOLAR_PULSE_X = {1.008F, 1.058F, 1.108F, 1.158F};

    // Exact 1:1 port mapping: EAST (+X = player LEFT = BlockFace.LEFT) is Water IN; WEST (-X = player RIGHT = BlockFace.RIGHT) is Gas OUT
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_INPUT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.EAST, 31.2F, 7.8F, 8.0F, 5.4F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_OUTPUT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.WEST, 0.8F, 7.8F, 8.0F, 5.4F);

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

        // =========================================================================
        // 1. FOUR DEDICATED OPAQUE FLUID COLUMNS — EXACT 1:1 GUI ORDER (Left -> Right)
        //    [1: Water H2O] -> [Rectifier + PEM Stack] -> [2: H2] [3: O2] [4: D2]
        // =========================================================================
        // Ensure backlit industrial sight-glass readability even inside shadowed bases
        int sightLight = LightTexture.pack(Math.max(12, LightTexture.block(packedLight)), LightTexture.sky(packedLight));
        float waterFloatY = 0.305F;
        float h2FloatY = 0.305F;
        float o2FloatY = 0.305F;
        float d2FloatY = 0.305F;

        // Tube #1 (Player Far-Left, HEAD cx=12.6 -> world 1.7875, r=2.15, inner glass Z=0.405..0.595): Water (H2O)
        if (waterFill > 0.01F) {
            float wave = active ? (Mth.sin(t * 2.1F) * 0.006F) : 0.0F;
            float topY = Mth.clamp(0.295F + waterFill * 0.495F + wave, 0.315F, 0.795F);
            waterFloatY = Mth.clamp(topY - 0.012F, 0.305F, 0.760F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_WATER,
                    1.710F, 0.295F, 0.408F, 1.865F, topY, 0.592F,
                    sightLight, 0.24F, 0.62F, 1.00F
            );
        }

        // Tube #2 (Player Right-1, FOOT cx=12.4 -> world 0.775, r=2.20, inner glass Z=0.402..0.598): Hydrogen (H2/LH2)
        if (h2Fill > 0.01F) {
            float wave = active ? (Mth.sin(t * 2.4F + 0.8F) * 0.007F) : 0.0F;
            float topY = Mth.clamp(0.295F + h2Fill * 0.495F + wave, 0.315F, 0.795F);
            h2FloatY = Mth.clamp(topY - 0.012F, 0.305F, 0.760F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_HYDROGEN,
                    0.695F, 0.295F, 0.405F, 0.855F, topY, 0.595F,
                    active ? LightTexture.FULL_BRIGHT : sightLight,
                    0.86F, 0.98F, 1.00F
            );
        }

        // Tube #3 (Player Right-2, FOOT cx=7.6 -> world 0.475, r=1.95, inner glass Z=0.417..0.583): Oxygen (O2/LOX)
        if (o2Fill > 0.01F) {
            float wave = active ? (Mth.sin(t * 2.0F + 1.6F) * 0.006F) : 0.0F;
            float topY = Mth.clamp(0.295F + o2Fill * 0.495F + wave, 0.315F, 0.795F);
            o2FloatY = Mth.clamp(topY - 0.012F, 0.305F, 0.760F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_OXYGEN,
                    0.406F, 0.295F, 0.420F, 0.544F, topY, 0.580F,
                    active ? LightTexture.FULL_BRIGHT : sightLight,
                    0.38F, 0.85F, 1.00F
            );
        }

        // Tube #4 (Player Far-Right, FOOT cx=3.5 -> world 0.21875, r=1.55, inner glass Z=0.440..0.560): Deuterium (D2)
        if (d2Fill > 0.01F) {
            float wave = active ? (Mth.sin(t * 1.8F + 2.4F) * 0.005F) : 0.0F;
            float topY = Mth.clamp(0.295F + d2Fill * 0.455F + wave, 0.315F, 0.758F);
            d2FloatY = Mth.clamp(topY - 0.012F, 0.305F, 0.725F);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, IndustrialMultiblockRenderHelper.SPRITE_HYDROGEN,
                    0.166F, 0.295F, 0.443F, 0.272F, topY, 0.557F,
                    active ? LightTexture.FULL_BRIGHT : sightLight,
                    0.74F, 0.36F, 1.00F
            );
        }

        // 1b. High-Contrast Orange-Banded Magnetic Level Floats inside ALL 4 Sight-Glass Columns!
        renderSightFloat(poseStack, buffer, 1.7875F, waterFloatY, 0.075F, 0.407F, 0.593F, sightLight);
        renderSightFloat(poseStack, buffer, 0.7750F, h2FloatY, 0.078F, 0.404F, 0.596F, sightLight);
        renderSightFloat(poseStack, buffer, 0.4750F, o2FloatY, 0.066F, 0.419F, 0.581F, sightLight);
        renderSightFloat(poseStack, buffer, 0.2188F, d2FloatY, 0.050F, 0.442F, 0.558F, sightLight);

        // =========================================================================
        // 2. ACTIVE ELECTROLYSIS: 2:1 Gas Effervescence + D2 Micro-Bubbles + 4-Plate PEM Pulse + LED
        //    (Strictly dark & stationary when amps == 0 — 100% State-Honest!)
        // =========================================================================
        if (active) {
            var glowVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            // 6 dense rising H2 cathode micro-bubble streams in Tube #2
            for (int i = 0; i < 6; i++) {
                float p = (t * 0.70F + i * 0.167F) % 1.0F;
                float by = 0.315F + p * 0.455F;
                float bx = H2_BUBBLE_X[i] + Mth.sin(t * 2.8F + i * 1.3F) * 0.008F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        bx - 0.011F, by, 0.404F, bx + 0.011F, by + 0.024F, 0.424F,
                        LightTexture.FULL_BRIGHT, 0.92F, 0.99F, 1.00F, 0.88F * (1.0F - p * 0.30F)
                );
            }
            // 3 O2 anode micro-bubble streams in Tube #3 (exact 2:1 stoichiometry!)
            for (int i = 0; i < 3; i++) {
                float p = (t * 0.54F + i * 0.333F) % 1.0F;
                float by = 0.315F + p * 0.455F;
                float bx = O2_BUBBLE_X[i] + Mth.sin(t * 2.2F + i * 2.1F) * 0.007F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        bx - 0.012F, by, 0.419F, bx + 0.012F, by + 0.026F, 0.439F,
                        LightTexture.FULL_BRIGHT, 0.42F, 0.90F, 1.00F, 0.86F * (1.0F - p * 0.30F)
                );
            }
            // 2 violet-cyan Deuterium (D2) micro-bubbles in Tube #4
            for (int i = 0; i < 2; i++) {
                float p = (t * 0.46F + i * 0.50F) % 1.0F;
                float by = 0.315F + p * 0.415F;
                float bx = D2_BUBBLE_X[i];
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        bx - 0.010F, by, 0.442F, bx + 0.010F, by + 0.022F, 0.460F,
                        LightTexture.FULL_BRIGHT, 0.82F, 0.56F, 1.00F, 0.92F
                );
            }

            // Sequential traveling cyan DC current pulse sweeping across the 4 clamped PEM bipolar plate gaps
            for (int k = 0; k < 4; k++) {
                float wave = 0.5F + 0.5F * Mth.sin(t * 4.8F - k * 1.25F);
                float alpha = (0.16F + 0.74F * wave * wave) * Math.max(0.35F, ampRatio);
                float px = BIPOLAR_PULSE_X[k];
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, glowVc,
                        px - 0.009F, 0.318F, 0.258F, px + 0.009F, 0.770F, 0.742F,
                        LightTexture.FULL_BRIGHT, 0.22F, 0.92F, 1.00F, alpha
                );
            }

            // Clean emerald active status LED on upper-left of Rectifier Cabinet (HEAD X=7.4..9.5 -> world 1.468..1.588)
            float pulse = 0.74F + 0.26F * Mth.sin(t * 2.4F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, glowVc,
                    1.468F, 0.776F, 0.060F, 1.588F, 0.838F, 0.084F,
                    LightTexture.FULL_BRIGHT, 0.20F, 0.98F, 0.60F, 0.90F * pulse
            );
        } else if (enabled && energy >= ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION) {
            var standbyVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, standbyVc,
                    1.468F, 0.776F, 0.060F, 1.588F, 0.838F, 0.084F,
                    LightTexture.FULL_BRIGHT, 1.00F, 0.76F, 0.18F, 0.36F
            );
        }

        // =========================================================================
        // 3. CENTER RECTIFIER INSTRUMENTATION & ARTICULATION (HEAD X=4.6..10.0 -> world 1.288..1.625)
        // =========================================================================
        // 3a. Analog Ammeter Needle (0A -> 240A, centered at HEAD X=8.4 -> world 1.525, Y=10.25/16=0.641, Z=0.074)
        poseStack.pushPose();
        poseStack.translate(1.525F, 0.641F, 0.074F);
        float ammeterDeg = -115.0F + ampRatio * 230.0F + (active ? Mth.sin(t * 6.0F) * 2.8F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(ammeterDeg));
        var needleVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_CONCRETE));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, needleVc,
                -0.007F, -0.009F, -0.005F, 0.007F, 0.056F, 0.005F,
                packedLight, 0.92F, 0.16F, 0.12F, 1.0F
        );
        var pinVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, pinVc,
                -0.012F, -0.012F, -0.008F, 0.012F, 0.012F, 0.007F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        poseStack.popPose();

        // 3b. Spinning Rear Recessed DC Rectifier Cooling Fan (HEAD X=7.4 -> world 1.4625, Y=11.0/16=0.6875, Z=0.850)
        poseStack.pushPose();
        poseStack.translate(1.4625F, 0.6875F, 0.850F);
        float fanAngle = active ? (((gameTime % 24000L) + partialTick) * 0.55F) : 0.40F;
        poseStack.mulPose(Axis.ZP.rotation(fanAngle));
        var fanSteelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.112F, -0.018F, -0.013F, 0.112F, 0.018F, 0.013F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanSteelVc, -0.018F, -0.112F, -0.013F, 0.018F, 0.112F, 0.013F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var fanHubVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanHubVc, -0.030F, -0.030F, -0.018F, 0.030F, 0.030F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 3c. Physical Toggling DC Circuit Breaker Lever (HEAD X=6.0 -> world 1.375, Y=11.0/16=0.688, Z=0.072)
        poseStack.pushPose();
        poseStack.translate(1.375F, 0.688F, 0.072F);
        poseStack.mulPose(Axis.XP.rotationDegrees(enabled ? -32.0F : 32.0F));
        var leverSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverSteel, -0.014F, -0.014F, -0.062F, 0.014F, 0.014F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var leverGrip = buffer.getBuffer(RenderType.entitySolid(enabled ? IndustrialMultiblockRenderHelper.TEX_COPPER : IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverGrip, -0.036F, -0.022F, -0.084F, 0.036F, 0.022F, -0.052F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 3d. Articulated Hinged Steel Breaker Service Door (swings OUTWARD toward -Z on right hinge HEAD X=4.95 -> world 1.309)
        poseStack.pushPose();
        poseStack.translate(1.309F, 0.688F, 0.069F);
        poseStack.mulPose(Axis.YP.rotationDegrees(105.0F * openT));
        var doorIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, -0.155F, -0.012F, 0.022F, 0.155F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.118F, -0.155F, -0.012F, 0.140F, 0.155F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, 0.132F, -0.012F, 0.140F, 0.155F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, 0.0F, -0.155F, -0.012F, 0.140F, -0.132F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var doorHandle = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorHandle, 0.112F, -0.040F, -0.024F, 0.134F, 0.040F, -0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 4. Dynamic 3D I/O Port Faceplates (EAST = Player Left Input; WEST = Player Right Output)
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            var io = be.getIOConfig();
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_INPUT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.LEFT)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_OUTPUT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.RIGHT)), packedLight);
        }

        // 5. Center Rectifier Tilted Diegetic OLED Telemetry Console (HEAD X=5.0..9.6 -> world 21.0..25.6, Y=3.3..7.5, Z=1.4, 22.5 deg)
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION, h2Fill > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION);
        String phase = be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS ? "GAS" : "LIQ";
        String telemetry = be.getElectrodeAmps() + "A " + phase;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                21.0F, 3.3F, 1.4F, 4.6F, 4.2F, 2.6F, 22.5F,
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
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW, cy, zFront, cx + halfW, cy + 0.032F, zFront + 0.018F, packedLight, 0.98F, 0.98F, 1.00F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW - 0.003F, cy + 0.008F, zFront - 0.003F, cx + halfW + 0.003F, cy + 0.024F, zFront + 0.018F, packedLight, 0.98F, 0.40F, 0.08F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW, cy, zBack - 0.018F, cx + halfW, cy + 0.032F, zBack, packedLight, 0.98F, 0.98F, 1.00F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, cx - halfW - 0.003F, cy + 0.008F, zBack - 0.018F, cx + halfW + 0.003F, cy + 0.024F, zBack + 0.003F, packedLight, 0.98F, 0.40F, 0.08F, 1.0F);
    }
}
