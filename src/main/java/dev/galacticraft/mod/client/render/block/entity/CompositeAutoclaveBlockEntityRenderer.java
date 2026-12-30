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
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;
        boolean active = be.isActiveCuring();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickCompositeAutoclave(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
        }

        // 1. Composite precursor preview visibly curing behind the armored circular front porthole (X=1.0, Y=1.09, Z=-0.85)
        ItemStack preview = be.getClientPreviewStack();
        if (!preview.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.00F, 1.09F, -0.84F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(Mth.sin(t * 0.6F) * 0.22F));
            }
            poseStack.scale(0.34F, 0.34F, 0.34F);
            this.itemRenderer.renderStatic(preview, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        ItemStack output = be.getClientOutputStack();

        // 2. 4-Spoke Copper Bayonet-Lock Hatch Handwheel centered on circular front porthole (1.00, 1.094, -0.945)
        poseStack.pushPose();
        poseStack.translate(1.00F, 1.094F, -0.945F);
        float pressureFrac = Mth.clamp((be.getPressureBar() - 1.0F) / 19.0F, 0.0F, 1.0F);
        float wheelRot = pressureFrac * 1.15F + (active ? Mth.sin(t * 1.6F) * 0.14F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(wheelRot));
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.17F, -0.022F, -0.018F, 0.17F, 0.022F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.022F, -0.17F, -0.018F, 0.022F, 0.17F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL)),
                -0.042F, -0.042F, -0.026F, 0.042F, 0.042F, 0.022F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 3. Pressurized N2 / Resin sight-gauge level inside left vertical cylinder (X:0.12..0.27, Y:0.79..1.39, Z:0.08..0.29)
        if (pressureFrac > 0.02F || active) {
            float lvl = Math.max(0.18F, pressureFrac);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS)),
                    0.125F, 0.795F, 0.085F, 0.265F, 0.795F + lvl * 0.59F, 0.285F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.35F, 0.82F, 1.0F, 0.56F
            );
        }

        // 4. Active pressurized thermal curing glow behind glass porthole + top amber strobe halo
        if (active) {
            float pulse = 0.62F + 0.38F * Mth.sin(t * 2.1F);
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.79F, 0.88F, -0.89F, 1.21F, 1.30F, -0.85F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.58F, 0.18F, 0.36F * pulse
            );
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.93F, 1.86F, 0.62F, 1.07F, 2.01F, 0.76F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.76F, 0.20F, 0.50F * pulse
            );
        }

        // 5. Dynamic discrete 3D I/O port overlays
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 6. External Diegetic Aerospace OLED Console (front-right pedestal: X:24.4..31.0, Y:6.8..11.3, Z:-15.0)
        long energy = be.getClientEnergySnapshot();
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
}
