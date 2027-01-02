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
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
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
 * Dynamic BER for the {@code 3x2x2} Sabatier Chemical Reactor:
 * renders 4-stage mechanical assembly, state-honest catalytic thermal core glow strictly when hot
 * or synthesizing (tinted by active chemical pathway), physical catalyst bed status strip (Nb/Pd),
 * 5 dynamic I/O port faceplates, and the front aerospace OLED telemetry console.
 */
@Environment(EnvType.CLIENT)
public class SabatierChemicalReactorBlockEntityRenderer implements BlockEntityRenderer<SabatierChemicalReactorBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, -15.7F, 8.4F, 8.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.7F, 8.4F, 8.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.WEST, -15.7F, 8.4F, 24.0F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.SOUTH, 8.0F, 8.4F, 31.6F, 7.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(5, Direction.EAST, 31.7F, 8.4F, 24.0F, 7.0F)
    };

    private final Font font;

    public SabatierChemicalReactorBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull SabatierChemicalReactorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull SabatierChemicalReactorBlockEntity be,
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
                    IndustrialMultiblockRenderHelper.TEX_COPPER,
                    -1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 2.0F);
            poseStack.popPose();
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.getMenuOpenAnimator().stepClient(gameTime);
        float t = ((gameTime % 24000L) + partialTick) * 0.20F;

        int reaction = be.getActiveReactionId();
        int tempC = be.getTemperatureC();
        boolean synthesizing = reaction != SabatierChemicalReactorBlockEntity.REACTION_NONE;
        boolean hot = tempC > 120;

        // 1. State-Honest Catalytic Pressure Core Glow (completely dark when cold/idle!)
        if (synthesizing || hot) {
            float heatFactor = Mth.clamp((tempC - 120.0F) / 280.0F, 0.15F, 1.0F);
            float pulse = synthesizing ? (0.72F + 0.28F * Mth.sin(t * 1.6F)) : 0.45F;
            float r = 1.00F;
            float g = 0.48F;
            float b = 0.16F;
            switch (reaction) {
                case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> {
                    r = 1.00F; g = 0.72F; b = 0.18F;
                }
                case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> {
                    r = 0.76F; g = 0.96F; b = 0.24F;
                }
                case SabatierChemicalReactorBlockEntity.REACTION_XENON -> {
                    r = 0.26F; g = 0.86F; b = 1.00F;
                }
                case SabatierChemicalReactorBlockEntity.REACTION_N2O4 -> {
                    r = 0.96F; g = 0.34F; b = 0.14F;
                }
                case SabatierChemicalReactorBlockEntity.REACTION_SRB_GRAIN -> {
                    r = 1.00F; g = 0.62F; b = 0.22F;
                }
                default -> {
                    // Methalox / preheating orange-amber glow
                }
            }
            var coreVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_COIL));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, coreVc,
                    0.30F, 1.02F, 0.74F, 0.70F, 1.53F, 1.26F,
                    LightTexture.FULL_BRIGHT, r, g, b, heatFactor * pulse * 0.78F
            );
        }

        // 2. Catalyst Bed Status Strip above Front Hatch (Nb = Cyan, Pd = Bright Gold, None = Dark)
        int catTier = be.getCatalystTier();
        if (catTier != SabatierChemicalReactorBlockEntity.CATALYST_NONE) {
            boolean palladium = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM;
            var catVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, catVc,
                    0.32F, 1.36F, 0.132F, 0.68F, 1.40F, 0.146F,
                    LightTexture.FULL_BRIGHT,
                    palladium ? 1.00F : 0.30F,
                    palladium ? 0.90F : 0.88F,
                    palladium ? 0.48F : 1.00F,
                    0.82F
            );
        }

        // 3. Dynamic 3D I/O Port Faceplates
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        // 4. Front Diegetic Aerospace OLED Telemetry Panel
        long energy = be.getClientEnergySnapshot();
        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                synthesizing, be.isReactorEnabled(), energy, SabatierChemicalReactorBlockEntity.ENERGY_CONSUMPTION,
                be.getClientProductFill() > 0.01F);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                synthesizing, be.isReactorEnabled(), energy, SabatierChemicalReactorBlockEntity.ENERGY_CONSUMPTION);
        String catTag = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM ? "Pd"
                : (catTier == SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM ? "Nb" : "--");
        String telemetry = tempC + "C " + catTag;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                19.7F, 5.3F, 0.35F, 9.4F, 5.8F, 0.0F, 0.0F,
                "SABAT", badge, badgeCol, telemetry,
                prog, energy, SabatierChemicalReactorBlockEntity.ENERGY_CAPACITY, 0xFFF5A623
        );

        poseStack.popPose();
    }
}
