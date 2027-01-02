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
 * Dynamic State-Honest BER for the compact {@code 2x1x1} PEM Electrolytic Separator:
 * renders separate live Water electrolyte, H2 gas meniscus, O2 separator fluid, and Deuterium (D2)
 * micro sight-tube levels inside the twin octagonal borosilicate glass chambers, rising H2/O2
 * electrolysis micro-bubbles &amp; central bipolar stack glow when DC current flows, physical
 * toggling DC breaker switch lever, articulated polycarbonate front safety visor driven by
 * {@code IndustrialMenuOpenAnimator}, dynamic MachineLib I/O port overlays, tilted diegetic OLED
 * console on the right rectifier cabinet, and client-side electrolysis effects.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorBlockEntityRenderer implements BlockEntityRenderer<ElectrolyticSeparatorBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_LEFT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, 0.8F, 7.8F, 8.0F, 6.0F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_RIGHT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.2F, 8.2F, 9.8F, 6.0F);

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

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitElectrolyzerVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickElectrolyticSeparator(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // 1. Left Octagonal Cathode Vessel (FOOT, cx=0.475, cz=0.50, Y: 0.325..0.765):
        //    Water electrolyte bath (strictly transparent at 0%) + upper H2 gas vapor shimmer when H2 stored
        if (waterFill > 0.01F || h2Fill > 0.01F || o2Fill > 0.01F || d2Fill > 0.01F) {
            var fluidVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            if (waterFill > 0.01F) {
                float waterTop = 0.325F + waterFill * 0.435F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, fluidVc,
                        0.265F, 0.325F, 0.290F, 0.685F, waterTop, 0.710F,
                        packedLight, 0.18F, 0.56F, 0.94F, 0.58F
                );
            }
            if (h2Fill > 0.01F) {
                float h2Bottom = Math.min(0.68F, 0.325F + waterFill * 0.34F);
                float h2Top = Math.min(0.768F, h2Bottom + h2Fill * (0.768F - h2Bottom));
                if (h2Top > h2Bottom + 0.01F) {
                    IndustrialMultiblockRenderHelper.drawBox(
                            poseStack, fluidVc,
                            0.275F, h2Bottom, 0.300F, 0.675F, h2Top, 0.700F,
                            active ? LightTexture.FULL_BRIGHT : packedLight,
                            0.72F, 0.94F, 1.00F, 0.40F
                    );
                }
            }
            // 2. Right Octagonal Anode Vessel (HEAD, cx=1.3625, cz=0.50, Y: 0.325..0.765):
            //    Pure O2 fluid/gas fill (completely independent from H2!)
            if (o2Fill > 0.01F) {
                float o2Top = 0.325F + o2Fill * 0.435F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, fluidVc,
                        1.200F, 0.325F, 0.338F, 1.525F, o2Top, 0.662F,
                        active ? LightTexture.FULL_BRIGHT : packedLight,
                        0.36F, 0.84F, 1.00F, 0.52F
                );
            }
            // 3. Front-Left Deuterium (D2) Micro Sight-Tube (HEAD X: 2.35..3.45 -> 1.155..1.208, Z: 0.145..0.195)
            if (d2Fill > 0.01F) {
                float d2Top = 0.345F + d2Fill * 0.370F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, fluidVc,
                        1.156F, 0.345F, 0.144F, 1.207F, d2Top, 0.195F,
                        active ? LightTexture.FULL_BRIGHT : packedLight,
                        0.68F, 0.48F, 1.00F, 0.72F
                );
            }
        }

        // 4. Active Electrolysis Micro-Bubbles + Central PEM Bipolar Stack Glow + Rectifier Beacon (strictly when amps > 0)
        if (active) {
            var bubbleVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            for (int i = 0; i < 3; i++) {
                float p = (t * 0.55F + i * 0.33F) % 1.0F;
                float by = 0.35F + p * 0.39F;
                // Left vessel H2 cathode micro-bubble
                float lx = 0.35F + i * 0.12F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, bubbleVc,
                        lx - 0.022F, by, 0.46F, lx + 0.022F, by + 0.045F, 0.52F,
                        LightTexture.FULL_BRIGHT, 0.86F, 0.97F, 1.0F, 0.76F
                );
                // Right vessel O2 anode micro-bubble
                float rx = 1.26F + i * 0.10F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, bubbleVc,
                        rx - 0.020F, by, 0.46F, rx + 0.020F, by + 0.042F, 0.52F,
                        LightTexture.FULL_BRIGHT, 0.38F, 0.88F, 1.0F, 0.72F
                );
            }
            // Subtle cyan electrolysis pulse between central PEM bipolar plates (X: 0.85..1.05)
            float pulse = 0.65F + 0.35F * Mth.sin(t * 2.0F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, bubbleVc,
                    0.865F, 0.32F, 0.28F, 1.045F, 0.76F, 0.72F,
                    LightTexture.FULL_BRIGHT, 0.30F, 0.88F, 1.0F, 0.22F * pulse
            );

            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    1.785F, 0.735F, 0.055F, 1.878F, 0.835F, 0.085F,
                    LightTexture.FULL_BRIGHT, 0.24F, 0.96F, 0.64F, 0.80F * pulse
            );
        } else if (enabled && energy >= ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION) {
            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    1.785F, 0.735F, 0.055F, 1.878F, 0.835F, 0.085F,
                    LightTexture.FULL_BRIGHT, 0.96F, 0.76F, 0.22F, 0.26F
            );
        }

        // 5. Physical Toggling DC Current Breaker Switch Lever (HEAD X=10.0..12.2 -> world X=1.694, Y=0.716, Z=0.068)
        //    Tilts UP (-32 deg) when current is ON, DOWN (+32 deg) when OFF!
        poseStack.pushPose();
        poseStack.translate(1.694F, 0.716F, 0.068F);
        poseStack.mulPose(Axis.XP.rotationDegrees(enabled ? -32.0F : 32.0F));
        var leverSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverSteel, -0.016F, -0.016F, -0.075F, 0.016F, 0.016F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var leverGrip = buffer.getBuffer(RenderType.entitySolid(enabled ? IndustrialMultiblockRenderHelper.TEX_COPPER : IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverGrip, -0.042F, -0.024F, -0.098F, 0.042F, 0.024F, -0.062F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 6. Articulated Hinged Polycarbonate Cell Inspection Safety Shield (flips +6 deg -> +74 deg on menu open!)
        //    Spans across both glass separator vessels & central bipolar stack, anchored to twin top copper knuckles
        //    Hinge pivot: X=0.90, Y=0.818, Z=0.145
        poseStack.pushPose();
        poseStack.translate(0.90F, 0.818F, 0.145F);
        poseStack.mulPose(Axis.XP.rotationDegrees(6.0F + 68.0F * openT));
        var guardIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, -0.66F, -0.44F, -0.016F, -0.62F, 0.0F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, 0.62F, -0.44F, -0.016F, 0.66F, 0.0F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, -0.66F, -0.46F, -0.018F, 0.66F, -0.425F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var guardHandle = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardHandle, -0.10F, -0.455F, -0.036F, 0.10F, -0.430F, -0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var guardGlass = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardGlass, -0.62F, -0.425F, -0.010F, 0.62F, 0.0F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 0.85F);
        poseStack.popPose();

        // 7. Dynamic 3D I/O Port Faceplates reading live MachineLib IOConfig faces
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            var io = be.getIOConfig();
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_LEFT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.LEFT)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_RIGHT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.RIGHT)), packedLight);
        }

        // 8. Right Rectifier Cabinet Tilted Diegetic OLED Console (HEAD X=9.7..14.5 -> world X=25.7..30.5, Y=3.9..7.9, Z=1.6, 22.5 deg)
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION, h2Fill > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, enabled, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION);
        String phase = be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS ? "GAS" : "LIQ";
        String telemetry = be.getElectrodeAmps() + "A " + phase;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                25.7F, 3.9F, 1.6F, 4.8F, 4.0F, 2.4F, 22.5F,
                "PEM", badge, badgeCol, telemetry,
                prog, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CAPACITY, 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
