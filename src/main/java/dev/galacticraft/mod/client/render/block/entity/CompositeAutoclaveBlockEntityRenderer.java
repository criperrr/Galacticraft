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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_STEEL);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.14F;
        boolean active = be.isActiveCuring();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickCompositeAutoclave(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
        }

        // 1. Composite precursor preview visibly curing behind the armored circular front porthole (center Y=1.1125)
        ItemStack preview = be.getClientPreviewStack();
        if (!preview.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.50F, 1.11F, 0.24F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(Mth.sin(t * 0.6F) * 0.22F));
            }
            poseStack.scale(0.38F, 0.38F, 0.38F);
            this.itemRenderer.renderStatic(preview, ItemDisplayContext.FIXED,
                    active ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 2. Finished cured composite sheet resting on right roller discharge tray
        ItemStack output = be.getClientOutputStack();
        if (!output.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.56F, 1.04F, 0.58F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.42F, 0.42F, 0.42F);
            this.itemRenderer.renderStatic(output, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 3. 4-Spoke Copper Bayonet-Lock Hatch Handwheel + central hub nut centered on circular porthole (0.50, 1.1125, 0.065)
        poseStack.pushPose();
        poseStack.translate(0.50F, 1.1125F, 0.065F);
        float pressureFrac = Mth.clamp((be.getPressureBar() - 1.0F) / 19.0F, 0.0F, 1.0F);
        float wheelRot = pressureFrac * 1.15F + (active ? Mth.sin(t * 1.6F) * 0.14F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotation(wheelRot));
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.17F, -0.022F, -0.018F, 0.17F, 0.022F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.022F, -0.17F, -0.018F, 0.022F, 0.17F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL)),
                -0.042F, -0.042F, -0.026F, 0.042F, 0.042F, 0.022F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 4. Pressurized N2 / Resin sight-gauge level inside left vertical cylinder (X:-0.80..-0.42, Y:1.08..1.72, Z:0.32..0.70)
        if (pressureFrac > 0.02F || active) {
            float lvl = Math.max(0.18F, pressureFrac);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS)),
                    -0.78F, 1.08F, 0.34F, -0.44F, 1.08F + lvl * 0.62F, 0.68F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.35F, 0.82F, 1.0F, 0.52F
            );
        }

        // 5. Active pressurized thermal curing glow behind glass porthole + top amber strobe halo
        if (active) {
            float pulse = 0.62F + 0.38F * Mth.sin(t * 2.1F);
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.29F, 0.88F, 0.14F, 0.71F, 1.34F, 0.21F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.58F, 0.18F, 0.34F * pulse
            );
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    0.42F, 1.85F, 0.31F, 0.58F, 2.00F, 0.47F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.76F, 0.20F, 0.50F * pulse
            );
        }

        // 6. External Diegetic Aerospace OLED Console (front-right kiosk: X:21.0..29.4, Y:16.0..21.6, Z:2.0)
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isPressurizeEnabled(), energy, 140L, !output.isEmpty());
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isPressurizeEnabled(), energy, 140L);
        String telemetry = be.getTemperature() + "C " + be.getPressureBar() + "bar";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                21.0F, 16.0F, 2.0F, 8.4F, 5.6F, 3.2F, 22.5F,
                "CLAVE", badge, badgeCol, telemetry,
                prog, energy, CompositeAutoclaveBlockEntity.ENERGY_CAPACITY, 0xFFF59E0B
        );

        poseStack.popPose();
    }
}
