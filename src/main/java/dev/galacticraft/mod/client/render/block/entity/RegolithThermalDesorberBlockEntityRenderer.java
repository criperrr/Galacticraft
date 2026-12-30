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
                    poseStack, buffer, be.getAssemblyProgress(), packedLight, IndustrialMultiblockRenderHelper.TEX_KILN);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float t = ((gameTime % 24000L) + partialTick) * 0.16F;
        boolean active = be.isActiveDesorbing();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickThermalDesorber(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
        }

        // 1. Visible regolith feedstock vibrating & feeding inside top conical hopper
        ItemStack reg = be.getClientRegolithStack();
        if (!reg.isEmpty()) {
            poseStack.pushPose();
            float vib = active ? (Mth.sin(t * 7.0F) * 0.015F) : 0.0F;
            poseStack.translate(0.50F + vib, 1.94F, 0.54F);
            if (active) {
                poseStack.mulPose(Axis.YP.rotation(t * 0.50F));
            }
            poseStack.scale(0.46F, 0.46F, 0.46F);
            this.itemRenderer.renderStatic(reg, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 2. Rotating external kiln bull-gear drive lugs revolving around horizontal drum axis (Y=1.175, Z=1.00)
        poseStack.pushPose();
        poseStack.translate(-0.07F, 1.175F, 1.00F);
        if (active) {
            poseStack.mulPose(Axis.XP.rotation(t * 0.75F));
        }
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        for (int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.XP.rotationDegrees(i * 90.0F));
            IndustrialMultiblockRenderHelper.drawBox(poseStack, copperVc, -0.065F, 0.41F, -0.055F, 0.065F, 0.465F, 0.055F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        poseStack.popPose();

        // 3. Active thermal ember glow in front firebox grate & rotary kiln viewing slit
        if (active || be.getTemperature() > 220) {
            float heatFrac = Mth.clamp((be.getTemperature() - 150.0F) / 550.0F, 0.25F, 1.0F);
            float pulse = (0.65F + 0.35F * Mth.sin(t * 2.2F)) * heatFrac;
            var moltenVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_MOLTEN));
            // Firebox hearth glow behind front steel bars
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    -0.11F, 0.31F, 0.16F, 0.98F, 0.68F, 0.205F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.46F, 0.12F, 0.46F * pulse
            );
            // Rotary kiln upper observation slit ember pulse
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, moltenVc,
                    -0.49F, 1.08F, 0.565F, 0.46F, 1.27F, 0.605F,
                    LightTexture.FULL_BRIGHT,
                    1.0F, 0.54F, 0.16F, 0.44F * pulse
            );
        }

        // 4. Dual Finned Cryogenic Gas Condenser Columns (Tower A = Solar Volatiles cyan, Tower B = He-3 mint)
        var cryoVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
        float g1 = be.getClientPrimaryGasFill();
        if (g1 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, cryoVc,
                    1.36F, 1.06F, 0.30F, 1.79F, 1.06F + g1 * 0.76F, 0.73F,
                    LightTexture.FULL_BRIGHT, 0.28F, 0.88F, 1.0F, 0.58F
            );
        }
        float g2 = be.getClientSecondaryGasFill();
        if (g2 > 0.01F) {
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, cryoVc,
                    1.35F, 1.06F, 1.25F, 1.80F, 1.06F + g2 * 0.78F, 1.70F,
                    LightTexture.FULL_BRIGHT, 0.60F, 0.96F, 0.72F, 0.58F
            );
        }

        // 5. External Diegetic Aerospace OLED Console (front-left low lectern: X:-14.2..-5.8, Y:6.6..12.2, Z:1.4)
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isHeaterEnabled(), energy, 140L, false);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isHeaterEnabled(), energy, 140L);
        String telemetry = be.getTemperature() + "C " + be.getVacuumPercent() + "%V";
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                -14.2F, 6.6F, 1.4F, 8.4F, 5.6F, 3.2F, 22.5F,
                "DESORB", badge, badgeCol, telemetry,
                prog, energy, RegolithThermalDesorberBlockEntity.ENERGY_CAPACITY, 0xFFEF6C27
        );

        poseStack.popPose();
    }
}
