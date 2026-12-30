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
import dev.galacticraft.mod.content.block.entity.machine.IndustrialRollingPressBlockEntity;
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
 * Dynamic BER for the {@code 2x1x1} Industrial Rolling Press:
 * animates the reciprocating hydraulic die ram + chrome piston stem, spinning steel discharge
 * rollers, live ingot-to-sheet flattening on the anvil, finished stock on the discharge table,
 * external diegetic OLED telemetry panel on the right pedestal, and client-side forming sparks/thumps.
 */
@Environment(EnvType.CLIENT)
public class IndustrialRollingPressBlockEntityRenderer implements BlockEntityRenderer<IndustrialRollingPressBlockEntity> {
    private static final float[] ROLLER_CENTERS_X = {1.106F, 1.281F, 1.456F};
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_LEFT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, net.minecraft.core.Direction.WEST, 0.6F, 7.8F, 8.0F, 6.6F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_BACK =
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, net.minecraft.core.Direction.SOUTH, 8.2F, 8.2F, 15.4F, 6.6F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_RIGHT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, net.minecraft.core.Direction.EAST, 31.4F, 7.4F, 9.8F, 6.0F);

    private final ItemRenderer itemRenderer;
    private final Font font;

    public IndustrialRollingPressBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull IndustrialRollingPressBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(
            @NotNull IndustrialRollingPressBlockEntity be,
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
        float t = ((gameTime % 24000L) + partialTick) * 0.26F;
        boolean active = be.isActiveRolling();
        long energy = be.getClientEnergySnapshot();

        if (active && be.getLevel() != null) {
            IndustrialMachineClientEffects.tickRollingPress(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
        }

        // 1. Reciprocating heavy copper die platen + chrome hydraulic piston stem
        //    (Smoothly retracts upward into maintenance clearance when idle & menu is open!)
        float drop = active ? (Mth.abs(Mth.sin(t)) * 0.24F) : (-0.065F * openT);
        var copperVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, copperVc,
                0.30F, 0.67F - drop, 0.24F, 0.74F, 0.79F - drop, 0.76F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );
        var rollerVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_ROLLER));
        IndustrialMultiblockRenderHelper.drawBox(
                poseStack, rollerVc,
                0.43F, 0.79F - drop, 0.41F, 0.61F, 0.86F, 0.59F,
                packedLight, 1.0F, 1.0F, 1.0F, 1.0F
        );

        // 2. Active spinning indicator splines on the 3 hardened-steel discharge rollers (HEAD right block)
        if (active) {
            for (float rx : ROLLER_CENTERS_X) {
                poseStack.pushPose();
                poseStack.translate(rx, 0.418F, 0.50F);
                poseStack.mulPose(Axis.ZP.rotation(-t * 1.4F));
                IndustrialMultiblockRenderHelper.drawBox(poseStack, rollerVc, -0.062F, -0.018F, -0.31F, 0.062F, 0.018F, 0.31F, packedLight, 0.92F, 0.96F, 1.0F, 1.0F);
                poseStack.popPose();
            }
            // Active pulsing throat work-light bar, micrometer scan bar & right pedestal top status beacon
            float strobe = 0.65F + 0.35F * Mth.sin(t * 2.0F);
            var amberVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, amberVc,
                    0.32F, 0.77F, 0.04F, 0.70F, 0.85F, 0.10F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.82F, 0.25F, 0.65F * strobe
            );
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, amberVc,
                    1.132F, 0.708F, 0.395F, 1.205F, 0.768F, 0.605F,
                    LightTexture.FULL_BRIGHT, 0.30F, 0.90F, 1.0F, 0.62F * strobe
            );
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, amberVc,
                    1.770F, 0.970F, 0.645F, 1.905F, 1.005F, 0.780F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.78F, 0.24F, 0.72F * strobe
            );
        } else if (be.isPressEnabled() && energy >= IndustrialRollingPressBlockEntity.ENERGY_PER_TICK) {
            // Subtle steady standby beacon on right pedestal (unlit when off/unpowered)
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack,
                    buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER)),
                    1.770F, 0.970F, 0.645F, 1.905F, 1.005F, 0.780F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.20F, 0.24F
            );
        }

        // 3. Input ingot resting on left anvil bed (flattens visibly as progress advances!)
        ItemStack inStack = be.getClientInputStack();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        if (!inStack.isEmpty()) {
            poseStack.pushPose();
            float flattenZ = active ? Mth.lerp(prog, 0.42F, 0.16F) : 0.44F;
            float stretchX = active ? Mth.lerp(prog, 0.46F, 0.58F) : 0.46F;
            poseStack.translate(0.52F + (active ? prog * 0.12F : 0.0F), 0.435F, 0.50F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(stretchX, 0.46F, flattenZ);
            this.itemRenderer.renderStatic(inStack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 4. Finished rolled sheet/plate/profile resting on right discharge rollers (HEAD block)
        ItemStack outStack = be.getClientOutputStack();
        if (!outStack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(1.29F, 0.50F, 0.50F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.48F, 0.48F, 0.48F);
            this.itemRenderer.renderStatic(outStack, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        }

        // 4b. Articulated Hinged Polycarbonate Safety Guard Shield over press throat (flips +8 deg -> +76 deg on menu open!)
        poseStack.pushPose();
        poseStack.translate(0.52F, 0.775F, 0.115F);
        poseStack.mulPose(Axis.XP.rotationDegrees(8.0F + 68.0F * openT));
        var guardIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, -0.28F, -0.26F, -0.02F, -0.24F, 0.0F, 0.02F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, 0.24F, -0.26F, -0.02F, 0.28F, 0.0F, 0.02F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardIron, -0.28F, -0.28F, -0.022F, 0.28F, -0.245F, 0.022F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var guardGlass = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, guardGlass, -0.24F, -0.245F, -0.014F, 0.24F, 0.0F, 0.014F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // 5. Dynamic discrete 3D I/O port overlays reading live MachineLib IOConfig faces
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            var io = be.getIOConfig();
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_LEFT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(dev.galacticraft.machinelib.api.util.BlockFace.LEFT)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_BACK,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(dev.galacticraft.machinelib.api.util.BlockFace.BACK)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_RIGHT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(dev.galacticraft.machinelib.api.util.BlockFace.RIGHT)), packedLight);
        }

        // 6. External Diegetic Aerospace OLED Console on right HEAD recessed alcove (x_right: 9.5..14.9 -> FOOT-relative x0=25.5)
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isPressEnabled(), energy, 80L, !outStack.isEmpty());
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isPressEnabled(), energy, 80L);
        String formLabel = switch (be.getRollForm()) {
            case INGOT -> "INGOT";
            case SHEET -> "SHEET";
            case PLATE -> "PLATE";
            case PROFILE -> "PROF";
        };
        String telemetry = (active ? "240t " : "0t   ") + formLabel;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                25.5F, 9.2F, 1.6F, 5.4F, 4.6F, 2.8F, 22.5F,
                "PRESS", badge, badgeCol, telemetry,
                prog, energy, IndustrialRollingPressBlockEntity.ENERGY_CAPACITY, 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
