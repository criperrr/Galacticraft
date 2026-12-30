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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Regolith Thermal Desorber:
 * renders 4-stage mechanical assembly, vibrating regolith in the top conical hopper, rotating kiln
 * bull-gear lugs, glowing firebox grate &amp; rotary drum embers, dual cryo-condenser gas columns,
 * external diegetic OLED telemetry panel, and client-side flame/frost particles &amp; thermal roar.
 */
@Environment(EnvType.CLIENT)
public class RegolithThermalDesorberBlockEntityRenderer implements BlockEntityRenderer<RegolithThermalDesorberBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, net.minecraft.core.Direction.WEST, -15.3F, 8.8F, 24.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, net.minecraft.core.Direction.SOUTH, 24.0F, 8.8F, 31.3F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, net.minecraft.core.Direction.EAST, 47.3F, 8.8F, 24.0F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, net.minecraft.core.Direction.WEST, -15.3F, 25.2F, 9.0F, 7.6F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(5, net.minecraft.core.Direction.EAST, 47.3F, 23.2F, 24.0F, 7.6F)
    };

    private final ItemRenderer itemRenderer;
    private final Font font;

    public RegolithThermalDesorberBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull RegolithThermalDesorberBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull RegolithThermalDesorberBlockEntity be,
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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_KILN,
                    -1.0F, 0.0F, 0.0F, 3.0F, 2.0F, 2.0F);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float t = ((gameTime % 24000L) + partialTick) * 0.16F;
        boolean active = be.isActiveDesorbing();
        long energy = be.getClientEnergySnapshot();

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitDesorberHopperDust(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickThermalDesorber(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // 1. Visible regolith feedstock vibrating & feeding inside open hollow 3D steel hopper on left (X=-0.49, Y=1.70, Z=0.56)
        ItemStack reg = be.getClientRegolithStack();
        if (!reg.isEmpty()) {
            poseStack.pushPose();
            float vib = active ? (Mth.sin(t * 7.0F) * 0.015F) : 0.0F;
            poseStack.translate(-0.49F + vib, 1.72F, 0.56F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(t * 0.50F));
            }
            poseStack.scale(0.46F, 0.46F, 0.46F);
            this.itemRenderer.renderStatic(reg, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 2. Rotating external kiln bull-gear drive lugs revolving around horizontal drum axis (X=0.844, Y=1.325, Z=1.00)
        poseStack.pushPose();
        poseStack.translate(0.844F, 1.325F, 1.00F);
        if (active) {
            poseStack.mulPose(Axis.XP.rotation(t * 0.75F));
        }
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        for (int i = 0; i < 6; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(i * 60.0F));
            IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.075F, 0.55F, -0.055F, 0.075F, 0.615F, 0.055F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        poseStack.popPose();

        // 3. Active thermal ember glow behind front 3D firebox steel grate bars & twin rotary drum slits
        if (active || be.getTemperature() > 220) {
            float heatFrac = Mth.clamp((be.getTemperature() - 150.0F) / 550.0F, 0.25F, 1.0F);
            float pulse = (0.65F + 0.35F * Mth.sin(t * 2.2F)) * heatFrac;
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.22F, 0.32F, 0.26F, 1.34F, 0.66F, 0.31F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.46F, 0.12F, 0.48F * pulse
            );
            // Twin rotary kiln observation slit ember pulses flanking the bull-gear
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.48F, 1.26F, 0.475F, 0.69F, 1.39F, 0.515F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.54F, 0.16F, 0.46F * pulse
            );
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.99F, 1.26F, 0.475F, 1.18F, 1.39F, 0.515F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.54F, 0.16F, 0.46F * pulse
            );
        }

        // 4. Dual Finned Cryogenic Gas Condenser Columns in stitched 4th column (X=2.475, Front Z=0.53, Rear Z=1.44)
        var cryoVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
        float g1 = be.getClientPrimaryGasFill();
        if (g1 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, cryoVc,
                    2.28F, 1.11F, 0.34F, 2.67F, 1.11F + g1 * 0.66F, 0.72F,
                    LightTexture.FULL_BRIGHT, 0.28F, 0.88F, 1.0F, 0.58F
            );
        }
        float g2 = be.getClientSecondaryGasFill();
        if (g2 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, cryoVc,
                    2.28F, 1.11F, 1.25F, 2.67F, 1.11F + g2 * 0.66F, 1.63F,
                    LightTexture.FULL_BRIGHT, 0.60F, 0.96F, 0.72F, 0.58F
            );
        }

        // 4b. Articulated Hinged Steel Intake Shutter Cover atop left feed hopper (opens +14 deg -> +78 deg on menu open!)
        poseStack.pushPose();
        poseStack.translate(-0.495F, 1.965F, 0.845F);
        poseStack.mulPose(Axis.XP.rotationDegrees(14.0F + 64.0F * openT));
        var lidIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        // Rear hinged shutter frame + cross rib (leaves front slot open so regolith stays visible when closed)
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidIron, -0.34F, 0.0F, -0.38F, 0.34F, 0.042F, 0.0F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var lidCopper = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, lidCopper, -0.14F, 0.042F, -0.34F, 0.14F, 0.075F, -0.28F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 4c. Dynamic Top Condenser Status Beacon Lamp (bright pulsing when desorbing, gentle standby when ready, dark when off)
        if (active) {
            float pulse = 0.62F + 0.38F * Mth.sin(t * 2.2F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER)),
                    2.408F, 1.908F, 0.465F, 2.542F, 2.002F, 0.595F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.58F, 0.18F, 0.72F * pulse
            );
        } else if (be.isHeaterEnabled() && energy >= RegolithThermalDesorberBlockEntity.ENERGY_PER_TICK) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER)),
                    2.408F, 1.908F, 0.465F, 2.542F, 2.002F, 0.595F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.20F, 0.24F
            );
        }

        // 5. Dynamic discrete 3D I/O port overlays (all 5 ports including stitched condenser tower)
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 6. External Diegetic Aerospace OLED Console (front-left pedestal: X:-13.8..-5.4, Y:7.6..13.0, Z:0.4)
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isHeaterEnabled(), energy, 140L, false);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isHeaterEnabled(), energy, 140L);
        String telemetry = be.getTemperature() + "C " + be.getVacuumPercent() + "%V";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                -13.8F, 7.6F, 0.4F, 8.4F, 5.4F, 3.0F, 22.5F,
                "DESORB", badge, badgeCol, telemetry,
                prog, energy, RegolithThermalDesorberBlockEntity.ENERGY_CAPACITY, 0xFFEF6C27
        );

        poseStack.popPose();
    }
}
