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
 * Dynamic BER for the compact {@code 2x1x1} PEM Electrolytic Separator:
 * renders live Water electrolyte and Oxygen chamber levels inside both glass cells, rising H2/O2
 * electrolysis micro-bubbles when DC current flows, active switch beacon, dynamic MachineLib I/O
 * port faceplates, and the diegetic OLED console on the right rectifier cabinet.
 */
@Environment(EnvType.CLIENT)
public class ElectrolyticSeparatorBlockEntityRenderer implements BlockEntityRenderer<ElectrolyticSeparatorBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_LEFT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, 0.2F, 7.7F, 8.0F, 5.4F);
    private static final IndustrialPortOverlayRenderer.PortFaceSpec PORT_RIGHT =
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.9F, 8.2F, 8.0F, 5.4F);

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
        float t = ((gameTime % 24000L) + partialTick) * 0.22F;

        boolean active = be.getElectrodeAmps() > 0;
        float waterFill = Mth.clamp(be.getClientWaterFill(), 0.0F, 1.0F);
        float h2Fill = Mth.clamp(be.getClientH2Fill(), 0.0F, 1.0F);
        float o2Fill = Mth.clamp(be.getClientO2Fill(), 0.0F, 1.0F);
        long energy = be.getClientEnergySnapshot();

        // 1. Left Cathode Cell (FOOT): Water electrolyte bath (strictly transparent at 0%)
        if (waterFill > 0.01F) {
            float topY = 0.37F + waterFill * 0.44F;
            var bathVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, bathVc,
                    0.24F, 0.37F, 0.22F, 0.77F, topY, 0.78F,
                    packedLight, 0.20F, 0.62F, 0.96F, 0.54F
            );
        }

        // 2. Right Anode Cell (HEAD): Separated Cryo/Gas Oxygen-Hydrogen chamber fill (strictly transparent at 0%)
        float rightFill = Math.max(o2Fill, h2Fill * 0.7F);
        if (rightFill > 0.01F) {
            float topY = 0.37F + rightFill * 0.44F;
            var gasVc = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, gasVc,
                    1.12F, 0.37F, 0.22F, 1.52F, topY, 0.78F,
                    active ? LightTexture.FULL_BRIGHT : packedLight,
                    0.46F, 0.88F, 1.00F, 0.48F
            );
        }

        // 3. Active Electrolysis Micro-Bubbles + DC Current Switch Indicator (strictly when amps > 0)
        if (active) {
            var bubbleVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            for (int i = 0; i < 3; i++) {
                float p = (t * 0.55F + i * 0.33F) % 1.0F;
                float by = 0.40F + p * 0.40F;
                // Cathode H2 micro-bubble
                float lx = 0.34F + i * 0.16F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, bubbleVc,
                        lx - 0.025F, by, 0.46F, lx + 0.025F, by + 0.05F, 0.52F,
                        LightTexture.FULL_BRIGHT, 0.85F, 0.96F, 1.0F, 0.75F
                );
                // Anode O2 micro-bubble
                float rx = 1.20F + i * 0.11F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, bubbleVc,
                        rx - 0.022F, by, 0.46F, rx + 0.022F, by + 0.045F, 0.52F,
                        LightTexture.FULL_BRIGHT, 0.42F, 0.90F, 1.0F, 0.72F
                );
            }
            float pulse = 0.65F + 0.35F * Mth.sin(t * 1.8F);
            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    1.74F, 0.68F, 0.02F, 1.83F, 0.79F, 0.055F,
                    LightTexture.FULL_BRIGHT, 0.25F, 0.95F, 0.65F, 0.75F * pulse
            );
        }

        // 4. Dynamic 3D I/O Port Faceplates from live MachineLib IOConfig
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            var io = be.getIOConfig();
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_LEFT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.LEFT)), packedLight);
            IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, PORT_RIGHT,
                    IndustrialPortOverlayRenderer.fromIoFace(io.get(BlockFace.RIGHT)), packedLight);
        }

        // 5. Right Rectifier Cabinet Diegetic OLED Panel
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, be.isCurrentEnabled(), energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION, h2Fill > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, be.isCurrentEnabled(), energy, ElectrolyticSeparatorBlockEntity.ENERGY_CONSUMPTION);
        String phase = be.getOutputPhase() == ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_GAS ? "GAS" : "LIQ";
        String telemetry = be.getElectrodeAmps() + "A " + phase;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                26.7F, 5.2F, 0.75F, 3.8F, 3.4F, 0.0F, 0.0F,
                "PEM", badge, badgeCol, telemetry,
                prog, energy, ElectrolyticSeparatorBlockEntity.ENERGY_CAPACITY, 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
