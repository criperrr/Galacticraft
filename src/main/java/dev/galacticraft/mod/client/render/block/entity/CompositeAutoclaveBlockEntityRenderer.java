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
import dev.galacticraft.mod.content.block.entity.machine.CompositeAutoclaveBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Composite Autoclave:
 * renders 4-stage mechanical assembly, pressurized curing chamber glow &amp; composite preview behind
 * the armored circular front porthole, spinning copper bayonet-lock wheel, pressurized sight-column
 * indicator, external diegetic OLED telemetry panel, and client-side steam particles/hiss.
 */
@Environment(EnvType.CLIENT)
public class CompositeAutoclaveBlockEntityRenderer implements BlockEntityRenderer<CompositeAutoclaveBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, net.minecraft.core.Direction.WEST, 0.6F, 8.8F, 24.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, net.minecraft.core.Direction.SOUTH, 24.0F, 8.8F, 31.3F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, net.minecraft.core.Direction.EAST, 31.3F, 8.8F, -8.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, net.minecraft.core.Direction.EAST, 31.3F, 8.8F, 8.0F, 8.0F)
    };

    private final ItemRenderer itemRenderer;
    private final Font font;

    public CompositeAutoclaveBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull CompositeAutoclaveBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull CompositeAutoclaveBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_STEEL,
                    0.0F, 0.0F, -1.0F, 2.0F, 2.0F, 2.0F);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;
        boolean active = be.isActiveCuring();
        long energy = be.getClientEnergySnapshot();

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitAutoclaveHatchVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickCompositeAutoclave(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // 1. Composite precursor preview resting on internal stainless curing rack inside hollow front chamber
        ItemStack preview = be.getClientPreviewStack();
        if (!preview.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.00F, 0.96F, -0.56F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(Mth.sin(t * 0.6F) * 0.22F));
            }
            poseStack.scale(0.36F, 0.36F, 0.36F);
            this.itemRenderer.renderStatic(preview, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        ItemStack output = be.getClientOutputStack();
        float pressureFrac = Mth.clamp((be.getPressureBar() - 1.0F) / 19.0F, 0.0F, 1.0F);

        // 2. Active pressurized thermal curing glow inside hollow chamber (ONLY when actively curing — dark when idle!)
        if (active) {
            float pulse = 0.62F + 0.38F * Mth.sin(t * 2.1F);
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.54F, 0.64F, -0.68F, 1.46F, 1.52F, -0.34F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.54F, 0.16F, 0.34F * pulse
            );
        }

        // 3. Complete Articulated Front Circular Armored Pressure Hatch Door pivoting cleanly on left vertical hinge!
        //    Phase 1 (0..0.35): Copper bayonet handwheel spins 180 deg to unlock cam-dogs.
        //    Phase 2 (0.20..1.00): Entire circular door + porthole + bezel + cam-dogs + wheel swings outward +78 deg on hinge!
        renderArticulatedPressureHatch(poseStack, buffer, packedLight, pressureFrac, active, t, openT);

        // 4. State-Honest Pressurized N2 / Catalyst sight-gauge fill inside clear neutral left glass cylinder
        //    (Strictly 0% / completely empty transparent glass when atmospheric & empty!)
        float sightFill = Math.max(be.getClientCatalystFill(), pressureFrac);
        if (sightFill > 0.02F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS)),
                    0.125F, 0.795F, 0.085F, 0.265F, 0.795F + Mth.clamp(sightFill, 0.0F, 1.0F) * 0.59F, 0.285F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.35F, 0.82F, 1.0F, 0.58F
            );
        }

        // 5. Dynamic Top Status Beacon Lamp (bright pulsing when curing, subtle standby when ready, dark when off)
        if (active) {
            float pulse = 0.62F + 0.38F * Mth.sin(t * 2.1F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER)),
                    0.932F, 1.858F, 0.620F, 1.068F, 2.008F, 0.756F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.78F, 0.22F, 0.72F * pulse
            );
        } else if (be.isPressurizeEnabled() && energy >= CompositeAutoclaveBlockEntity.ENERGY_PER_TICK) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER)),
                    0.932F, 1.858F, 0.620F, 1.068F, 2.008F, 0.756F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.20F, 0.24F
            );
        }

        // 6. Dynamic discrete 3D I/O port overlays
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 7. External Diegetic Aerospace OLED Console (front-right pedestal: X:24.4..31.0, Y:6.8..11.3, Z:-15.0)
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isPressurizeEnabled(), energy, 140L, !output.isEmpty());
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isPressurizeEnabled(), energy, 140L);
        String telemetry = be.getTemperature() + "C " + be.getPressureBar() + "bar";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                24.4F, 6.8F, -15.0F, 6.6F, 4.5F, 2.6F, 22.5F,
                "CLAVE", badge, badgeCol, telemetry,
                prog, energy, CompositeAutoclaveBlockEntity.ENERGY_CAPACITY, 0xFFF59E0B
        );

        poseStack.popPose();
    }

    private static void renderArticulatedPressureHatch(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            float pressureFrac,
            boolean active,
            float t,
            float openT
    ) {
        final float px = 5.4F / 16.0F;
        final float py = 17.5F / 16.0F;
        final float pz = -13.6F / 16.0F;
        final float s = 1.0F / 16.0F;

        float wheelUnlock = IndustrialMultiblockRenderHelper.smoothStep(0.0F, 0.35F, openT);
        float swingT = IndustrialMultiblockRenderHelper.smoothStep(0.20F, 1.00F, openT);

        poseStack.pushPose();
        poseStack.translate(px, py, pz);
        if (swingT > 0.001F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(78.0F * swingT));
        }

        // Helper coordinates relative to hinge pivot (5.4, 17.5, -13.6) in model pixels
        // Pass A: Dark Titanium armored octagonal hatch door plates framing hollow viewing porthole (12.4..19.6, 13.9..21.1)
        var tiVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_TITANIUM));
        drawPxBox(poseStack, tiVc, 8.6F - 5.4F, 21.1F - 17.5F, -14.4F + 13.6F, 23.4F - 5.4F, 25.8F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, tiVc, 8.6F - 5.4F, 9.2F - 17.5F, -14.4F + 13.6F, 23.4F - 5.4F, 13.9F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, tiVc, 6.8F - 5.4F, 12.6F - 17.5F, -14.4F + 13.6F, 12.4F - 5.4F, 22.4F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, tiVc, 19.6F - 5.4F, 12.6F - 17.5F, -14.4F + 13.6F, 25.2F - 5.4F, 22.4F - 17.5F, -13.2F + 13.6F, s, packedLight);

        // Pass B: Steel top/bottom door arches, twin hinge arms & horizontal porthole bezel bars
        var steelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        drawPxBox(poseStack, steelVc, 11.2F - 5.4F, 25.8F - 17.5F, -14.3F + 13.6F, 20.8F - 5.4F, 27.0F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, steelVc, 11.2F - 5.4F, 8.0F - 17.5F, -14.3F + 13.6F, 20.8F - 5.4F, 9.2F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, steelVc, 5.8F - 5.4F, 13.2F - 17.5F, -14.6F + 13.6F, 9.6F - 5.4F, 14.8F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, steelVc, 5.8F - 5.4F, 20.2F - 17.5F, -14.6F + 13.6F, 9.6F - 5.4F, 21.8F - 17.5F, -13.2F + 13.6F, s, packedLight);
        drawPxBox(poseStack, steelVc, 11.6F - 5.4F, 21.1F - 17.5F, -14.95F + 13.6F, 20.4F - 5.4F, 22.1F - 17.5F, -13.5F + 13.6F, s, packedLight);
        drawPxBox(poseStack, steelVc, 11.6F - 5.4F, 12.9F - 17.5F, -14.95F + 13.6F, 20.4F - 5.4F, 13.9F - 17.5F, -13.5F + 13.6F, s, packedLight);

        // Pass C: Dark Iron vertical porthole bezel cheeks & inner gasket lip
        var ironVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        drawPxBox(poseStack, ironVc, 11.6F - 5.4F, 13.9F - 17.5F, -14.95F + 13.6F, 12.4F - 5.4F, 21.1F - 17.5F, -13.5F + 13.6F, s, packedLight);
        drawPxBox(poseStack, ironVc, 19.6F - 5.4F, 13.9F - 17.5F, -14.95F + 13.6F, 20.4F - 5.4F, 21.1F - 17.5F, -13.5F + 13.6F, s, packedLight);

        // Pass D: 6 Perimeter Copper Bayonet Cam-Dog Clamps (retract slightly inward during unlock phase)
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        float camRetract = 0.55F * wheelUnlock;
        float[][] camOffsets = {{0.0F, 9.6F}, {0.0F, -9.6F}, {7.4F, 6.2F}, {7.4F, -6.2F}, {9.6F, 0.0F}, {-7.4F, 6.2F}};
        for (float[] cam : camOffsets) {
            float len = Mth.sqrt(cam[0] * cam[0] + cam[1] * cam[1]);
            float rx = len > 0.01F ? (cam[0] / len) * camRetract : 0.0F;
            float ry = len > 0.01F ? (cam[1] / len) * camRetract : 0.0F;
            float cx = (16.0F - 5.4F) + cam[0] - rx;
            float cy = cam[1] - ry;
            drawPxBox(poseStack, copperVc, cx - 0.9F, cy - 0.9F, -14.9F + 13.6F, cx + 0.9F, cy + 0.9F, -13.2F + 13.6F, s, packedLight);
        }

        // Pass E: Rotating 4-Spoke Copper Bayonet-Lock Handwheel centered on circular hatch
        poseStack.pushPose();
        poseStack.translate((16.0F - 5.4F) * s, 0.0F, (-15.12F + 13.6F) * s);
        float wheelRot = pressureFrac * 1.15F + wheelUnlock * Mth.PI + (active ? Mth.sin(t * 1.6F) * 0.14F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(wheelRot));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.17F, -0.022F, -0.018F, 0.17F, 0.022F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.022F, -0.17F, -0.018F, 0.022F, 0.17F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL)),
                -0.042F, -0.042F, -0.026F, 0.042F, 0.042F, 0.022F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // Pass F: Clear Reinforced Glass Porthole (drawn LAST for crisp alpha blending over interior & item!)
        var glassVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        drawPxBox(poseStack, glassVc, 12.4F - 5.4F, 13.9F - 17.5F, -14.35F + 13.6F, 19.6F - 5.4F, 21.1F - 17.5F, -13.85F + 13.6F, s, packedLight);

        poseStack.popPose();
    }

    private static void drawPxBox(
            PoseStack poseStack,
            com.mojang.blaze3d.vertex.VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float s,
            int light
    ) {
        IndustrialMultiblockRenderHelper.drawBox(poseStack, vc, x0 * s, y0 * s, z0 * s, x1 * s, y1 * s, z1 * s, light, 1.0F, 1.0F, 1.0F, 1.0F);
    }
}
