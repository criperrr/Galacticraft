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
 * State-honest, zero-alloc BER for the {@code 3x2x2} Sabatier Chemical Reactor multiblock ({@code machine_v5}):
 * <ul>
 *   <li><b>4 Dedicated Opaque Fluid Columns (1:1 GUI Left -&gt; Right Order):</b>
 *       Player Left ({@code +X}) twin Reagent sight columns ({@code RA}, {@code RB}) and Player Right
 *       ({@code -X}) twin Product sight columns ({@code PA}, {@code PB}) rendered opaque via
 *       {@link IndustrialMultiblockRenderHelper#drawFluidBox} using real animated fluid sprites.</li>
 *   <li><b>Visible Fixed-Bed Catalyst Cartridge &amp; Exothermic Core:</b> Physical Nb/Pd metallic catalyst
 *       pellet bars seated inside the recessed borosilicate sight chamber, with reaction-tinted thermal glow
 *       and animated rising exothermic micro-pulses strictly while synthesizing or hot ({@code >120C}).</li>
 *   <li><b>Live Physical Instrumentation &amp; Articulation:</b> Rotating analog core temperature needle
 *       ({@code 20C -> 450C}), toggling reactor power breaker lever + status LED, spinning WEST condenser
 *       exhaust fan, outward-opening articulated armored viewport hatch ({@code IndustrialMenuOpenAnimator}),
 *       5 dynamic I/O port overlays, and a tilted {@code 22.5 deg} aerospace OLED telemetry console.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class SabatierChemicalReactorBlockEntityRenderer implements BlockEntityRenderer<SabatierChemicalReactorBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, -15.2F, 8.2F, 8.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.2F, 8.2F, 8.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.WEST, -15.2F, 8.2F, 24.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.SOUTH, 8.0F, 8.2F, 31.2F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(5, Direction.EAST, 31.2F, 8.2F, 24.0F, 6.8F)
    };

    // Exact 1:1 GUI Left -> Right centers (px / 16): RA (+X), RB (+X), PA (-X), PB (-X)
    private static final float CX_RA = 26.6F / 16.0F;
    private static final float CX_RB = 20.4F / 16.0F;
    private static final float CX_PA = -4.4F / 16.0F;
    private static final float CX_PB = -10.6F / 16.0F;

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
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float time = (gameTime % 24000L) + partialTick;

        int reaction = be.getActiveReactionId();
        int tempC = be.getTemperatureC();
        int catTier = be.getCatalystTier();
        boolean enabled = be.isReactorEnabled();
        boolean synthesizing = reaction != SabatierChemicalReactorBlockEntity.REACTION_NONE;
        boolean hot = tempC > 120;
        long energy = be.getClientEnergySnapshot();
        int sightLight = LightTexture.pack(Math.max(12, LightTexture.block(packedLight)), LightTexture.sky(packedLight));

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitSabatierHatchVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (synthesizing) {
                IndustrialMachineClientEffects.tickSabatierReactor(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // =========================================================================
        // 1. FOUR DEDICATED OPAQUE FLUID COLUMNS — EXACT 1:1 GUI ORDER (Left -> Right)
        //    [RA][RB] (+X Player Left) -> [Central Catalytic Vessel] -> [PA][PB] (-X Player Right)
        // =========================================================================
        renderFluidColumn(poseStack, buffer, CX_RA, be.getClientReagentFill(), be.getClientReagentAFluid(), synthesizing, time, 0.0F, sightLight);
        renderFluidColumn(poseStack, buffer, CX_RB, be.getClientReagentBFill(), be.getClientReagentBFluid(), synthesizing, time, 1.4F, sightLight);
        renderFluidColumn(poseStack, buffer, CX_PA, be.getClientProductFill(), be.getClientProductAFluid(), synthesizing, time, 2.7F,
                synthesizing ? LightTexture.FULL_BRIGHT : sightLight);
        renderFluidColumn(poseStack, buffer, CX_PB, be.getClientProductBFill(), be.getClientProductBFluid(), synthesizing, time, 4.1F,
                synthesizing ? LightTexture.FULL_BRIGHT : sightLight);

        // =========================================================================
        // 2. VISIBLE FIXED-BED CATALYST CARTRIDGE BARS INSIDE RECESSED SIGHT CHAMBER
        //    Chamber interior: X=3.8..12.2px (0.24..0.76), Y=17.2..24.4px (1.075..1.525), Z=10.6..17.4px (0.66..1.09)
        // =========================================================================
        if (catTier != SabatierChemicalReactorBlockEntity.CATALYST_NONE) {
            boolean palladium = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM;
            var catMetal = buffer.getBuffer(RenderType.entitySolid(
                    palladium ? IndustrialMultiblockRenderHelper.TEX_AMBER : IndustrialMultiblockRenderHelper.TEX_ROLLER));
            float cr = palladium ? 1.00F : 0.72F;
            float cg = palladium ? 0.90F : 0.92F;
            float cb = palladium ? 0.56F : 1.00F;
            // 3 stacked horizontal catalyst pellet cartridge tiers visible cleanly through borosilicate glass
            for (int tier = 0; tier < 3; tier++) {
                float y0 = 1.115F + tier * 0.135F;
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, catMetal,
                        0.315F, y0, 0.700F, 0.685F, y0 + 0.072F, 1.020F,
                        synthesizing ? LightTexture.FULL_BRIGHT : sightLight, cr, cg, cb, 1.0F
                );
            }
        }

        // =========================================================================
        // 3. STATE-HONEST EXOTHERMIC CATALYTIC REACTION GLOW & RISING REACTION PULSES
        //    100% dark when cold & idle!
        // =========================================================================
        if (synthesizing || hot) {
            float heatFactor = Mth.clamp((tempC - 120.0F) / 280.0F, 0.18F, 1.0F);
            float pulse = synthesizing ? (0.72F + 0.28F * Mth.sin(time * 0.30F)) : 0.42F;
            float r = 1.00F;
            float g = 0.50F;
            float b = 0.16F;
            switch (reaction) {
                case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> { r = 1.00F; g = 0.74F; b = 0.20F; }
                case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> { r = 0.76F; g = 0.96F; b = 0.24F; }
                case SabatierChemicalReactorBlockEntity.REACTION_XENON -> { r = 0.26F; g = 0.88F; b = 1.00F; }
                case SabatierChemicalReactorBlockEntity.REACTION_N2O4 -> { r = 0.98F; g = 0.34F; b = 0.14F; }
                case SabatierChemicalReactorBlockEntity.REACTION_SRB_GRAIN -> { r = 1.00F; g = 0.62F; b = 0.22F; }
                default -> { /* Methalox exothermic orange-amber */ }
            }
            var coreVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_COIL));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, coreVc,
                    0.295F, 1.075F, 0.650F, 0.705F, 1.525F, 1.060F,
                    LightTexture.FULL_BRIGHT, r, g, b, heatFactor * pulse * 0.72F
            );
            // 4 rising exothermic micro-reaction bubbles inside front glass plane (Z=0.58..0.64) while synthesizing
            if (synthesizing) {
                for (int p = 0; p < 4; p++) {
                    float phase = ((time * 0.045F) + p * 0.25F) % 1.0F;
                    float py = 1.06F + phase * 0.48F;
                    float px = 0.34F + (p % 2) * 0.28F + Mth.sin(time * 0.22F + p * 2.1F) * 0.04F;
                    IndustrialMultiblockRenderHelper.drawBox(
                            poseStack, coreVc,
                            px - 0.022F, py - 0.022F, 0.575F, px + 0.022F, py + 0.022F, 0.625F,
                            LightTexture.FULL_BRIGHT, r, Math.min(1.0F, g + 0.18F), Math.min(1.0F, b + 0.18F), 0.90F
                    );
                }
            }
            // Top SRV dome thermal beacon ring (X=8.0, Y=30.0..31.4, Z=14.8)
            var beaconVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, beaconVc,
                    0.370F, 1.880F, 0.795F, 0.630F, 1.965F, 1.055F,
                    LightTexture.FULL_BRIGHT, r, g, b, 0.76F * pulse
            );
        }

        // =========================================================================
        // 4. PHYSICAL INSTRUMENTATION, COOLING FAN & POWER BREAKER
        //    4a. Analog Core Temperature Gauge Needle (cx=14.8/16=0.925, cy=6.2/16=0.3875, z=0.116)
        // =========================================================================
        float tempRatio = Mth.clamp((tempC - 20.0F) / 430.0F, 0.0F, 1.0F);
        float needleDeg = -118.0F + tempRatio * 236.0F + (synthesizing ? Mth.sin(time * 0.38F) * 2.5F : 0.0F);
        poseStack.pushPose();
        poseStack.translate(0.925F, 0.3875F, 0.116F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(needleDeg));
        var needleVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_AMBER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, needleVc, -0.008F, -0.012F, -0.008F, 0.008F, 0.068F, 0.006F, sightLight, 0.96F, 0.24F, 0.16F, 1.0F);
        poseStack.popPose();

        // 4b. Reactor Power Breaker Lever (pivot X=1.3/16=0.08125, Y=7.4/16=0.4625, Z=0.118) + Status LED
        poseStack.pushPose();
        poseStack.translate(0.08125F, 0.4625F, 0.118F);
        poseStack.mulPose(Axis.XP.rotationDegrees(enabled ? -32.0F : 32.0F));
        var leverSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverSteel, -0.014F, -0.014F, -0.064F, 0.014F, 0.014F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var leverGrip = buffer.getBuffer(RenderType.entitySolid(enabled ? IndustrialMultiblockRenderHelper.TEX_COPPER : IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverGrip, -0.036F, -0.022F, -0.088F, 0.036F, 0.022F, -0.054F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        if (energy >= SabatierChemicalReactorBlockEntity.ENERGY_CONSUMPTION || synthesizing) {
            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    0.020F, 0.545F, 0.104F, 0.142F, 0.578F, 0.118F,
                    LightTexture.FULL_BRIGHT,
                    enabled ? 0.24F : 0.96F,
                    enabled ? 0.94F : 0.24F,
                    enabled ? 0.42F : 0.22F,
                    synthesizing ? 0.92F : 0.42F
            );
        }

        // 4c. Spinning 4-Blade WEST (-X) Exothermic Condenser Exhaust Fan (X=-13.9/16=-0.869, Y=20.4/16=1.275, Z=22.0/16=1.375)
        poseStack.pushPose();
        poseStack.translate(-0.869F, 1.275F, 1.375F);
        float fanAngle = (synthesizing || hot) ? (time * (synthesizing ? 0.48F : 0.22F)) : 0.40F;
        poseStack.mulPose(Axis.XP.rotation(fanAngle));
        var fanVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanVc, -0.018F, -0.175F, -0.032F, 0.018F, 0.175F, 0.032F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanVc, -0.018F, -0.032F, -0.175F, 0.018F, 0.032F, 0.175F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var fanHub = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, fanHub, -0.034F, -0.040F, -0.040F, 0.034F, 0.040F, 0.040F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // =========================================================================
        // 5. ARTICULATED OUTWARD-OPENING ARMORED VIEWPORT HATCH (openT: 0 -> 1)
        //    Left hinge pivot at copper knuckles: X=12.6/16=0.7875, Y=20.7/16=1.29375, Z=7.7/16=0.48125
        //    Framed hollow steel viewport spans [-0.575..0.0] in local X; rotating -95 deg around +Y swings OUTWARD!
        // =========================================================================
        poseStack.pushPose();
        poseStack.translate(0.7875F, 1.29375F, 0.48125F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-95.0F * openT));
        var doorIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, -0.575F, -0.355F, -0.016F, -0.520F, 0.355F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorIron, -0.055F, -0.355F, -0.016F, 0.005F, 0.355F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var doorSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorSteel, -0.575F, 0.300F, -0.018F, 0.005F, 0.355F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorSteel, -0.575F, -0.355F, -0.018F, 0.005F, -0.300F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var doorLatch = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, doorLatch, -0.552F, -0.078F, -0.036F, -0.522F, 0.078F, -0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // =========================================================================
        // 6. DYNAMIC 3D I/O PORT FACEPLATES & TILTED AEROSPACE OLED CONSOLE (22.5 deg)
        // =========================================================================
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
        boolean anyProd = be.getClientProductFill() > 0.01F || be.getClientProductBFill() > 0.01F;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                synthesizing, enabled, energy, SabatierChemicalReactorBlockEntity.ENERGY_CONSUMPTION, anyProd);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                synthesizing, enabled, energy, SabatierChemicalReactorBlockEntity.ENERGY_CONSUMPTION);
        String catTag = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM ? "Pd"
                : (catTier == SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM ? "Nb" : "--");
        String telemetry = tempC + "C " + catTag;
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                4.0F, 4.0F, 1.6F, 8.0F, 5.2F, 2.8F, 22.5F,
                "SABAT", badge, badgeCol, telemetry,
                prog, energy, SabatierChemicalReactorBlockEntity.ENERGY_CAPACITY, 0xFFF5A623
        );

        poseStack.popPose();
    }

    private static void renderFluidColumn(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            float cx,
            float rawFill,
            @NotNull String fluidPath,
            boolean active,
            float time,
            float phaseOffset,
            int light
    ) {
        float fill = Mth.clamp(rawFill, 0.0F, 1.0F);
        if (fill <= 0.01F) {
            return;
        }
        boolean gas = IndustrialMultiblockRenderHelper.isGasFluidPath(fluidPath);
        float wave = active ? (Mth.sin(time * 0.22F + phaseOffset) * 0.007F) : 0.0F;
        float span = Mth.clamp(fill * 0.755F + wave, 0.023F, 0.760F);
        float y0 = gas ? (1.695F - span) : 0.935F;
        float y1 = gas ? 1.695F : (0.935F + span);
        var vis = IndustrialMultiblockRenderHelper.resolveFluidVisual(fluidPath);
        IndustrialMultiblockRenderHelper.drawFluidBox(
                poseStack, buffer, vis.sprite(),
                cx - 0.098F, y0, 0.405F, cx + 0.098F, y1, 0.645F,
                light, vis.r(), vis.g(), vis.b()
        );
    }
}
