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
 * State-honest, zero-alloc BER for the {@code 3x2x2} Cryogenic Gas Plant multiblock ({@code machine_v5}):
 * <ul>
 *   <li><b>5 Dedicated Opaque Fluid Columns (1:1 GUI Left -&gt; Right Order):</b>
 *       Far-Left ({@code +X}) Gas Input sight column ({@code GAS_INPUT_TANK}) and 4 Right ({@code -X})
 *       Cryogenic Output Dewar columns ({@code O0..O3}) rendered opaque via
 *       {@link IndustrialMultiblockRenderHelper#drawFluidBox} using real animated fluid sprites.</li>
 *   <li><b>6-Blade Titanium Turboexpander Impeller:</b> Spins cleanly inside the open EAST ({@code +X})
 *       conical intake shroud strictly when active.</li>
 *   <li><b>Cold-Box Frost Buildup &amp; Top Beacon:</b> Crystalline cryogenic frost coats the 5 central
 *       ribbed copper Joule-Thomson serpentines strictly while active.</li>
 *   <li><b>Live Physical Instrumentation &amp; Articulation:</b> Rotating analog cryo pressure needle,
 *       flipping Mode Selector Lever + mode LED, rotating 4-spoke copper purge handwheel, outward-opening
 *       articulated cold-box hatch ({@code IndustrialMenuOpenAnimator}), 5 dynamic I/O overlays,
 *       and a tilted {@code 22.5 deg} aerospace OLED telemetry console.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class CryogenicGasPlantBlockEntityRenderer implements BlockEntityRenderer<CryogenicGasPlantBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.WEST, -15.2F, 8.2F, 24.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.2F, 8.2F, 24.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.WEST, -15.2F, 8.2F, 8.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(4, Direction.EAST, 31.2F, 8.2F, 8.0F, 6.8F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(5, Direction.SOUTH, 8.0F, 8.2F, 31.2F, 6.8F)
    };

    // Exact 1:1 GUI Left -> Right centers (px / 16) for Output Dewars O0, O1, O2, O3
    private static final float[] OUTPUT_DEWAR_CX = {
            1.8F / 16.0F,
            -2.8F / 16.0F,
            -7.4F / 16.0F,
            -12.0F / 16.0F
    };
    private static final float[] COIL_Y_CENTER = {
            15.875F / 16.0F,
            18.475F / 16.0F,
            21.075F / 16.0F,
            23.675F / 16.0F,
            26.275F / 16.0F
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
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float time = (gameTime % 24000L) + partialTick;

        boolean active = be.isActiveCryo();
        boolean liquefyMode = be.getOperatingMode() == CryogenicGasPlantBlockEntity.MODE_LIQUEFY_GAS;
        long energy = be.getClientEnergySnapshot();
        int sightLight = LightTexture.pack(Math.max(12, LightTexture.block(packedLight)), LightTexture.sky(packedLight));

        if (be.getLevel() != null) {
            if (be.getMenuOpenAnimator().consumeOpenBurst()) {
                IndustrialMachineClientEffects.emitCryoHatchVent(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing());
            }
            if (active) {
                IndustrialMachineClientEffects.tickCryogenicGasPlant(be.getLevel(), be.getBlockPos(), be.getSubZoneFacing(), gameTime);
            }
        }

        // =========================================================================
        // 1. FIVE DEDICATED OPAQUE FLUID COLUMNS — EXACT 1:1 GUI ORDER (Left -> Right)
        //    [Tank 0: Gas Feed (+X)] -> [Cold Box Coils] -> [O0][O1][O2][O3] (-X)
        //    Gases accumulate TOP-DOWN; cryogenic liquids pool BOTTOM-UP!
        // =========================================================================
        float inFill = Mth.clamp(be.getClientInputFill(), 0.0F, 1.0F);
        if (inFill > 0.01F) {
            String inPath = be.getClientInFluid();
            boolean gas = IndustrialMultiblockRenderHelper.isGasFluidPath(inPath);
            float wave = active ? (Mth.sin(time * 0.22F) * 0.008F) : 0.0F;
            float span = Mth.clamp(inFill * 0.765F + wave, 0.025F, 0.770F);
            float y0 = gas ? (1.705F - span) : 0.935F;
            float y1 = gas ? 1.705F : (0.935F + span);
            var vis = IndustrialMultiblockRenderHelper.resolveFluidVisual(inPath);
            IndustrialMultiblockRenderHelper.drawFluidBox(
                    poseStack, buffer, vis.sprite(),
                    1.462F, y0, 0.340F, 1.688F, y1, 0.610F,
                    sightLight, vis.r(), vis.g(), vis.b()
            );
        }

        boolean anyOutFilled = false;
        for (int i = 0; i < 4; i++) {
            float fill = Mth.clamp(be.getClientOutFill(i), 0.0F, 1.0F);
            if (fill > 0.01F) {
                anyOutFilled = true;
                float cx = OUTPUT_DEWAR_CX[i];
                String outPath = be.getClientOutFluid(i);
                boolean gas = IndustrialMultiblockRenderHelper.isGasFluidPath(outPath);
                float wave = active ? (Mth.sin(time * 0.24F + i * 1.1F) * 0.007F) : 0.0F;
                float span = Mth.clamp(fill * 0.755F + wave, 0.023F, 0.760F);
                float y0 = gas ? (1.695F - span) : 0.935F;
                float y1 = gas ? 1.695F : (0.935F + span);
                var vis = IndustrialMultiblockRenderHelper.resolveFluidVisual(outPath);
                IndustrialMultiblockRenderHelper.drawFluidBox(
                        poseStack, buffer, vis.sprite(),
                        cx - 0.068F, y0, 0.445F, cx + 0.068F, y1, 0.630F,
                        active ? LightTexture.FULL_BRIGHT : sightLight,
                        vis.r(), vis.g(), vis.b()
                );
            }
        }

        // =========================================================================
        // 2. SPINNING 6-BLADE TITANIUM TURBOEXPANDER IMPELLER (EAST +X Mouth)
        //    Center: X=29.5/16=1.844, Y=21.6/16=1.350, Z=21.0/16=1.3125
        // =========================================================================
        poseStack.pushPose();
        poseStack.translate(1.844F, 1.350F, 1.3125F);
        float spinAngle = active ? (time * (liquefyMode ? 0.22F : 0.56F)) : 0.35F;
        poseStack.mulPose(Axis.XP.rotation(spinAngle));
        var bladeVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_ROLLER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, bladeVc, -0.022F, -0.215F, -0.036F, 0.022F, 0.215F, 0.036F, packedLight, 0.92F, 0.96F, 1.00F, 1.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(60.0F));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, bladeVc, -0.022F, -0.215F, -0.036F, 0.022F, 0.215F, 0.036F, packedLight, 0.92F, 0.96F, 1.00F, 1.0F);
        poseStack.mulPose(Axis.XP.rotationDegrees(60.0F));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, bladeVc, -0.022F, -0.215F, -0.036F, 0.022F, 0.215F, 0.036F, packedLight, 0.92F, 0.96F, 1.00F, 1.0F);
        var hubVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hubVc, -0.042F, -0.046F, -0.046F, 0.048F, 0.046F, 0.046F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // =========================================================================
        // 3. STATE-HONEST COLD-BOX FROST BUILDUP ON 5 COPPER COILS & TOP BEACON
        //    Strictly dry/dark when idle!
        // =========================================================================
        if (active) {
            float pulse = 0.42F + 0.16F * Mth.sin(time * 0.16F);
            var frostVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            for (int c = 0; c < COIL_Y_CENTER.length; c++) {
                float cy = COIL_Y_CENTER[c];
                float coilWave = 0.85F + 0.15F * Mth.sin(time * 0.20F + c * 0.9F);
                IndustrialMultiblockRenderHelper.drawBox(
                        poseStack, frostVc,
                        0.415F, cy - 0.048F, 0.462F, 1.085F, cy + 0.048F, 0.935F,
                        LightTexture.FULL_BRIGHT, 0.72F, 0.95F, 1.00F, pulse * coilWave
                );
            }
            // Top Cryogenic Active Status Beacon (X=10.8..13.2, Y=29.6..31.4, Z=14.0..16.4)
            var beaconVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_AMBER));
            float bPulse = 0.65F + 0.35F * Mth.sin(time * 0.28F);
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, beaconVc,
                    0.672F, 1.852F, 0.872F, 0.828F, 1.968F, 1.028F,
                    LightTexture.FULL_BRIGHT,
                    liquefyMode ? 0.68F : 0.26F,
                    liquefyMode ? 0.56F : 0.92F,
                    1.00F, 0.85F * bPulse
            );
        }

        // =========================================================================
        // 4. PHYSICAL INSTRUMENTATION & CONTROLS
        //    4a. Analog Cryo Pressure Gauge Needle (cx=18.5/16=1.15625, cy=5.8/16=0.3625, z=0.116)
        // =========================================================================
        float pressRatio = liquefyMode
                ? (active ? 0.82F : Mth.clamp(inFill * 0.65F, 0.05F, 0.65F))
                : Mth.clamp(be.getPressureMilliAtm() / 2500.0F + (active ? 0.28F : 0.0F), 0.0F, 1.0F);
        float needleDeg = -118.0F + pressRatio * 236.0F + (active ? Mth.sin(time * 0.45F) * 3.5F : 0.0F);
        poseStack.pushPose();
        poseStack.translate(1.15625F, 0.3625F, 0.116F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(needleDeg));
        var needleVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_AMBER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, needleVc, -0.008F, -0.012F, -0.008F, 0.008F, 0.068F, 0.006F, sightLight, 0.96F, 0.24F, 0.16F, 1.0F);
        poseStack.popPose();

        // 4b. Physical Mode Selector Lever (pivot X=18.5/16=1.15625, Y=10.1/16=0.63125, Z=0.118) + Mode LED
        poseStack.pushPose();
        poseStack.translate(1.15625F, 0.63125F, 0.118F);
        poseStack.mulPose(Axis.XP.rotationDegrees(liquefyMode ? 30.0F : -30.0F));
        var leverSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverSteel, -0.014F, -0.014F, -0.064F, 0.014F, 0.014F, 0.010F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var leverKnob = buffer.getBuffer(RenderType.entitySolid(liquefyMode ? IndustrialMultiblockRenderHelper.TEX_AMBER : IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, leverKnob, -0.036F, -0.022F, -0.088F, 0.036F, 0.022F, -0.054F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        if (active || energy >= CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION) {
            var ledVc = buffer.getBuffer(RenderType.entityTranslucentEmissive(IndustrialMultiblockRenderHelper.TEX_CRYO_GLASS));
            IndustrialMultiblockRenderHelper.drawBox(
                    poseStack, ledVc,
                    1.088F, 0.688F, 0.104F, 1.224F, 0.718F, 0.118F,
                    LightTexture.FULL_BRIGHT,
                    liquefyMode ? 0.70F : 0.24F,
                    liquefyMode ? 0.56F : 0.94F,
                    1.00F, active ? 0.90F : 0.34F
            );
        }

        // 4c. 4-Spoke Copper Cryogenic Purge Handwheel (cx=5.9/16=0.36875, cy=7.6/16=0.475, z=0.062)
        poseStack.pushPose();
        poseStack.translate(0.36875F, 0.475F, 0.062F);
        float wheelDeg = (liquefyMode ? 45.0F : 0.0F) + (active ? Mth.sin(time * 0.09F) * 14.0F : 0.0F);
        poseStack.mulPose(Axis.ZP.rotationDegrees(wheelDeg));
        var wheelVc = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, -0.085F, -0.014F, -0.012F, 0.085F, 0.014F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, -0.014F, -0.085F, -0.012F, 0.014F, 0.085F, 0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, -0.085F, 0.068F, -0.014F, 0.085F, 0.092F, 0.014F, packedLight, 0.92F, 0.92F, 0.92F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, -0.085F, -0.092F, -0.014F, 0.085F, -0.068F, 0.014F, packedLight, 0.92F, 0.92F, 0.92F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, -0.092F, -0.085F, -0.014F, -0.068F, 0.085F, 0.014F, packedLight, 0.92F, 0.92F, 0.92F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, wheelVc, 0.068F, -0.085F, -0.014F, 0.092F, 0.085F, 0.014F, packedLight, 0.92F, 0.92F, 0.92F, 1.0F);
        poseStack.popPose();

        // =========================================================================
        // 5. ARTICULATED OUTWARD-OPENING COLD-BOX CRYO-ACCESS HATCH (openT: 0 -> 1)
        //    Left hinge pivot at copper knuckles: X=17.4/16=1.0875, Y=21.1/16=1.31875, Z=3.5/16=0.21875
        //    Door spans [-0.675..0.0] in local X; rotating -95 deg around +Y swings OUTWARD toward -Z player!
        // =========================================================================
        poseStack.pushPose();
        poseStack.translate(1.0875F, 1.31875F, 0.21875F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-95.0F * openT));
        var hatchIron = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_IRON));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchIron, -0.675F, -0.425F, -0.016F, -0.615F, 0.425F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchIron, -0.055F, -0.425F, -0.016F, 0.005F, 0.425F, 0.016F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var hatchSteel = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_STEEL));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchSteel, -0.675F, 0.365F, -0.018F, 0.005F, 0.425F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchSteel, -0.675F, -0.425F, -0.018F, 0.005F, -0.365F, 0.018F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var hatchHandle = buffer.getBuffer(RenderType.entitySolid(IndustrialMultiblockRenderHelper.TEX_COPPER));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchHandle, -0.648F, -0.085F, -0.036F, -0.618F, 0.085F, -0.012F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        var hatchGlass = buffer.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, hatchGlass, -0.615F, -0.365F, -0.008F, -0.055F, 0.365F, 0.008F, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        // =========================================================================
        // 6. DYNAMIC 3D I/O PORT FACEPLATES & TILTED AEROSPACE OLED CONSOLE (22.5 deg)
        // =========================================================================
        if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
            for (var spec : PORT_SPECS) {
                IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffer, spec, be.getPortMode(spec.portNumber()), packedLight);
            }
        }

        float prog = (float) be.getProgress() / (float) CryogenicGasPlantBlockEntity.CYCLE_TICKS;
        String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                active, true, energy, CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION, anyOutFilled);
        int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                active, true, energy, CryogenicGasPlantBlockEntity.ENERGY_CONSUMPTION);
        String telemetry = liquefyMode
                ? "LIQ -183C"
                : String.format("ATM %.1fa", be.getPressureMilliAtm() / 1000.0F);
        IndustrialDiegeticDisplayRenderer.renderOledPanel(
                this.font, be.getBlockPos(), poseStack, buffer,
                8.2F, 4.0F, 1.6F, 8.0F, 5.2F, 2.8F, 22.5F,
                "CRYO", badge, badgeCol, telemetry,
                prog, energy, CryogenicGasPlantBlockEntity.ENERGY_CAPACITY, liquefyMode ? 0xFFA78BFA : 0xFF38D9F5
        );

        poseStack.popPose();
    }
}
