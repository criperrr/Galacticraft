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
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Cryogenic Gas Plant:
 * renders 4-stage mechanical assembly, spinning 4-blade atmospheric intake turbine inside the West
 * cowling, active cryogenic frost shimmer on the central Joule-Thomson heat exchanger, live liquid
 * levels inside both right cryogenic dewar sight tanks, mode LED indicator, 5 dynamic I/O ports,
 * and the front aerospace OLED telemetry console.
 */
@Environment(EnvType.CLIENT)
public class CryogenicGasPlantBlockEntityRenderer implements BlockEntityRenderer<CryogenicGasPlantBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, -15.7F, 8.6F, 24.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.7F, 8.6F, 24.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.WEST, -15.7F, 8.6F, 8.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.EAST, 31.7F, 8.6F, 8.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(5, Direction.SOUTH, 8.0F, 8.6F, 31.6F, 7.0F)
    };

    private final Font font;

    public CryogenicGasPlantBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull CryogenicGasPlantBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull CryogenicGasPlantBlockEntity be,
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
                    IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS,
                    -1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 2.0F);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        boolean active = be.isActiveCryo();
        boolean liquefyMode = be.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS;
        float speed = active ? (liquefyMode ? 0.14F : 0.44F) : 0.0F;
        float spin = ((gameTime % 24000L) + partialTick) * speed;

        // 1. Spinning 4-blade Atmospheric Intake Turbine Rotor inside West Cowling Mouth (X=-13.8..-12.6, Y=22.6, Z=16.0)
        poseStack.pushPose();
        poseStack.translate(-0.835F, 1.4125F, 1.00F);
        if (active) {
            poseStack.mulPose(Axis.XP.rotation(spin));
        }
        var bladeVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_ROLLER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, bladeVc, -0.025F, -0.32F, -0.055F, 0.025F, 0.32F, 0.055F, packedLight, 0.90F, 0.94F, 0.98F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, bladeVc, -0.025F, -0.055F, -0.32F, 0.025F, 0.055F, 0.32F, packedLight, 0.90F, 0.94F, 0.98F, 1.0F);
        poseStack.popPose();

        // 2. Active Cryogenic Frost Shimmer on Central Finned Condenser (strictly when active)
        if (active) {
            float pulse = 0.20F + 0.10F * Mth.sin(((gameTime % 24000L) + partialTick) * 0.18F);
            var frostVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, frostVc,
                    0.09F, 0.98F, 0.62F, 0.91F, 1.64F, 1.72F,
                    LightTexture.FULL_BRIGHT, 0.72F, 0.93F, 1.00F, pulse
            );
        }

        // 3. Twin Right Cryogenic Dewar Sight Tanks: Live Cryo Liquid Fill (strictly empty at 0%)
        float out0 = Mth.clamp(be.getClientOut0Fill(), 0.0F, 1.0F);
        float out1 = Mth.clamp(be.getClientOut1Fill(), 0.0F, 1.0F);
        if (out0 > 0.01F || out1 > 0.01F) {
            var cryoVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            if (out0 > 0.01F) {
                float top0 = 0.96F + out0 * 0.74F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, cryoVc,
                        1.18F, 0.96F, 0.25F, 1.79F, top0, 0.87F,
                        active ? LightTexture.FULL_BRIGHT : packedLight,
                        0.38F, 0.86F, 1.00F, 0.64F
                );
            }
            if (out1 > 0.01F) {
                float top1 = 0.96F + out1 * 0.74F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, cryoVc,
                        1.18F, 0.96F, 1.13F, 1.79F, top1, 1.75F,
                        active ? LightTexture.FULL_BRIGHT : packedLight,
                        0.56F, 0.74F, 0.98F, 0.64F
                );
            }
        }

        // 4. Mode Selector LED Indicator (strictly when active or powered standby)
        long energy = be.getClientEnergySnapshot();
        if (active || energy >= CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION) {
            float alpha = active ? 0.82F : 0.28F;
            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    0.13F, 0.88F, 0.068F, 0.39F, 0.94F, 0.082F,
                    LightTexture.FULL_BRIGHT,
                    liquefyMode ? 0.68F : 0.24F,
                    liquefyMode ? 0.56F : 0.92F,
                    1.00F, alpha
            );
        }

        // 5. Dynamic 3D I/O Port Faceplates
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 6. Front Diegetic Aerospace OLED Telemetry Panel
        float prog = (float) be.getProgress() / (float) CryogenicGasPlantBlockEntity.CYCLE_TICKS;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, true, energy, CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION, out0 > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, true, energy, CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION);
        String telemetry = liquefyMode
                ? "LIQ -183C"
                : String.format("ATM %.1fa", be.getPressureMilliAtm() / 1000.0F);
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                1.7F, 5.3F, 0.35F, 7.4F, 6.2F, 0.0F, 0.0F,
                "CRYO", badge, badgeCol, telemetry,
                prog, energy, CryogenicGasPlantBlockEntity.ENERGY_CAPACITY, liquefyMode ? 0xFFA78BFA : 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
