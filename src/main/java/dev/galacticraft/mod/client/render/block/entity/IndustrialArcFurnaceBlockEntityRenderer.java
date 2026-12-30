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
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Motion-only BlockEntityRenderer for the {@code 3x2x2} Industrial Arc Furnace.
 *
 * <p>When assembled ({@code ASSEMBLING=false}), the entire static {@code 3x2x2} Dark-Titanium hull is baked in
 * chunk VBOs by Sodium via {@code models/block/machine_v5/industrial_arc_furnace.json}, and this BER renders ONLY
 * live articulated &amp; emissive mechanisms: 3 descending graphite electrodes with water-cooled copper clamp rings,
 * double-sided volumetric electric arcs, incandescent molten alloy bath, and the switchgear live status beacon.
 *
 * <p>During the 4-stage mechanical assembly ({@code ASSEMBLING=true}, {@code 0..80 ticks}), renders the
 * physical 4-stage assembly sequence: (1) titanium chassis locks, (2) copper busbars/ports slide &amp; bolt,
 * (3) crucible hearth &amp; electrode gantry seat on rails, (4) status beacon &amp; OLED boot-up.
 */
@Environment(EnvType.CLIENT)
public class IndustrialArcFurnaceBlockEntityRenderer implements BlockEntityRenderer<IndustrialArcFurnaceBlockEntity> {
    private static final IndustrialPortOverlayRenderer.PortFaceSpec[] PORT_SPECS = {
            new IndustrialPortOverlayRenderer.PortFaceSpec(1, Direction.SOUTH, -10.0F, 9.0F, 31.5F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(2, Direction.EAST, 31.5F, 9.0F, 8.5F, 8.0F),
            new IndustrialPortOverlayRenderer.PortFaceSpec(3, Direction.EAST, 31.5F, 9.0F, 23.5F, 8.0F)
    };

    private static final ResourceLocation TEX_TITANIUM = Constant.id("textures/block/machine_v5/dark_titanium_chassis.png");
    private static final ResourceLocation TEX_IRON = Constant.id("textures/block/machine_v5/dark_iron.png");
    private static final ResourceLocation TEX_COPPER = Constant.id("textures/block/machine_v5/machined_copper.png");
    private static final ResourceLocation TEX_AMBER = Constant.id("textures/block/machine_v5/safety_amber.png");
    private static final ResourceLocation TEX_MOLTEN = Constant.id("textures/block/machine_v5/molten_metal_emissive.png");

    private final ItemRenderer itemRenderer;
    private final Font font;

    public IndustrialArcFurnaceBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.font = context.getFont();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull IndustrialArcFurnaceBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public void render(
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int packedLight,
            int packedOverlay
    ) {
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        be.stepClientAnimation(gameTime);

        poseStack.pushPose();
        // Rotate around master block center (0.5, 0, 0.5) to match canonical NORTH front (-Z)
        poseStack.translate(0.5, 0.0, 0.5);
        Direction facing = be.getSubZoneFacing();
        float yaw = switch (facing) {
            case SOUTH -> 180.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(-0.5, 0.0, -0.5);

        float phase = be.getLevel() != null
                ? ((Math.floorMod(be.getLevel().getGameTime(), 2400L) + partialTick) * 0.15F)
                : 0.0F;

        boolean assemblingState = be.getBlockState().hasProperty(IndustrialArcFurnaceBlock.ASSEMBLING)
                && be.getBlockState().getValue(IndustrialArcFurnaceBlock.ASSEMBLING);
        if (be.isAssembling() || assemblingState) {
            renderFourStageMechanicalAssembly(be, partialTick, poseStack, buffers, packedLight, packedOverlay);
        } else {
            renderArticulatedMechanisms(this.itemRenderer, be, partialTick, phase, poseStack, buffers, packedLight, packedOverlay);
            boolean smelting = be.isActiveSmelting();
            if (smelting && be.getLevel() != null) {
                IndustrialMachineClientEffects.tickArcFurnace(be.getLevel(), be.getBlockPos(), facing, gameTime);
            }
            long energy = be.getClientEnergySnapshot();
            float prog = be.getMaxProgress() > 0 ? (float) be.getProgress() / (float) be.getMaxProgress() : 0.0F;
            String badge = IndustrialDiegeticDisplayRenderer.resolveStatusBadge(
                    smelting, be.isLeverEngaged(), energy, IndustrialArcFurnaceBlockEntity.ENERGY_PER_TICK, !be.getClientOutputStack().isEmpty());
            int badgeCol = IndustrialDiegeticDisplayRenderer.resolveStatusColor(
                    smelting, be.isLeverEngaged(), energy, IndustrialArcFurnaceBlockEntity.ENERGY_PER_TICK);
            String telemetry = be.getTemperatureK() + "K " + (be.isLeverEngaged() ? "ARC-ON" : "STDBY");
            IndustrialDiegeticDisplayRenderer.renderOledPanel(
                    this.font, be.getBlockPos(), poseStack, buffers,
                    -14.2F, 7.6F, 2.0F, 8.4F, 5.6F, 3.4F, 22.5F,
                    "ARC", badge, badgeCol, telemetry,
                    prog, energy, IndustrialArcFurnaceBlockEntity.ENERGY_CAPACITY, 0xFFF5A623
            );
            if (IndustrialPortOverlayRenderer.isWithinRenderDistance(be.getBlockPos())) {
                for (var spec : PORT_SPECS) {
                    IndustrialPortOverlayRenderer.renderPortOverlay(poseStack, buffers, spec, be.getPortMode(spec.portNumber()), packedLight);
                }
            }
        }

        poseStack.popPose();
    }

    /**
     * 4-stage mechanical assembly animation (never grows from the floor):
     * Stage 1 (0-25%): Dark-titanium chassis bays lock inward.
     * Stage 2 (25-50%): Copper busbars &amp; heat-exchanger assemblies slide into sockets.
     * Stage 3 (50-80%): Crucible hearth &amp; 3 graphite electrodes seat on rails with weld arc.
     * Stage 4 (80-100%): Status beacon &amp; OLED telemetry desk boot up.
     */
    private static void renderFourStageMechanicalAssembly(
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        float t = Mth.clamp((be.getAssemblyTicks() + partialTick) / (float) IndustrialArcFurnaceBlockEntity.ASSEMBLY_DURATION_TICKS, 0.0F, 1.0F);
        float s1 = smoothStep(t, 0.00F, 0.25F);
        float s2 = smoothStep(t, 0.25F, 0.50F);
        float s3 = smoothStep(t, 0.50F, 0.80F);
        float s4 = smoothStep(t, 0.80F, 1.00F);

        VertexConsumer titanium = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_TITANIUM));
        float spreadX = (1.0F - s1) * 0.45F;
        emitBox(poseStack, titanium, -0.95F - spreadX, 0.0F, 0.05F, -0.15F - spreadX, 1.85F, 1.90F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, titanium, 1.15F + spreadX, 0.0F, 0.05F, 1.95F + spreadX, 1.85F, 1.90F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, titanium, -0.95F, 1.72F + (1.0F - s1) * 0.35F, 0.05F, 1.95F, 1.96F + (1.0F - s1) * 0.35F, 1.95F, light, overlay, 255, 255, 255, 255);

        if (s2 > 0.01F) {
            VertexConsumer copper = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_COPPER));
            float slideZ = (1.0F - s2) * 0.55F;
            emitBox(poseStack, copper, -0.80F, 0.35F, 1.45F + slideZ, -0.25F, 1.55F, 1.88F + slideZ, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, copper, 1.32F, 1.05F, 0.65F + slideZ, 1.78F, 1.46F, 1.60F + slideZ, light, overlay, 255, 255, 255, 255);
        }

        if (s3 > 0.01F) {
            VertexConsumer iron = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_IRON));
            float dropY = (1.0F - s3) * 0.65F;
            emitBox(poseStack, iron, -0.05F, 0.05F, 0.15F, 1.05F, 0.72F, 1.40F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.19F, 1.04F + dropY, 0.41F, 0.31F, 1.64F + dropY, 0.53F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.44F, 1.02F + dropY, 0.53F, 0.56F, 1.64F + dropY, 0.65F, light, overlay, 255, 255, 255, 255);
            emitBox(poseStack, iron, 0.69F, 1.04F + dropY, 0.41F, 0.81F, 1.64F + dropY, 0.53F, light, overlay, 255, 255, 255, 255);
            if (s3 < 0.95F) {
                emitVolumetricArc(poseStack, buffers.getBuffer(RenderType.lightning()), 0.50F, 0.75F, 0.48F, 0.32F, 1.0F, 0.72F, 0.25F);
            }
        }

        if (s4 > 0.01F) {
            VertexConsumer amber = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_AMBER));
            int alpha = (int) (255.0F * s4);
            emitBox(poseStack, amber, -0.82F, 0.92F, 0.23F, -0.42F, 1.02F, 0.27F, LightTexture.FULL_BRIGHT, overlay, 255, 255, 255, alpha);
        }
    }

    private static void renderArticulatedMechanisms(
            @NotNull ItemRenderer itemRenderer,
            @NotNull IndustrialArcFurnaceBlockEntity be,
            float partialTick,
            float phase,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        boolean smelting = be.isActiveSmelting();
        boolean leverOn = be.isLeverEngaged();
        float openT = be.getMenuOpenAnimator().getSmoothOpenProgress(partialTick);
        float maintRetract = smelting ? 0.0F : (openT * 0.075F);
        float electrodeDrop = be.getClientElectrodeBlend(partialTick) * 0.38F - maintRetract;
        float jitter = smelting ? Mth.sin(phase * 9.0F) * 0.012F : 0.0F;

        // 1. Three descending graphite electrodes aligned 1:1 beneath overhead porcelain insulator collars
        VertexConsumer iron = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_IRON));
        emitBox(poseStack, iron, 0.19F, 1.04F - electrodeDrop + jitter, 0.41F, 0.31F, 1.64F - electrodeDrop, 0.53F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, iron, 0.44F, 1.02F - electrodeDrop - jitter, 0.53F, 0.56F, 1.64F - electrodeDrop, 0.65F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, iron, 0.69F, 1.04F - electrodeDrop + jitter, 0.41F, 0.81F, 1.64F - electrodeDrop, 0.53F, light, overlay, 255, 255, 255, 255);

        // 1b. Machined mid-joint graphite electrode coupler collars riding midway down each column
        emitBox(poseStack, iron, 0.175F, 1.24F - electrodeDrop + jitter, 0.395F, 0.325F, 1.29F - electrodeDrop + jitter, 0.545F, light, overlay, 215, 225, 235, 255);
        emitBox(poseStack, iron, 0.425F, 1.24F - electrodeDrop - jitter, 0.515F, 0.575F, 1.29F - electrodeDrop - jitter, 0.665F, light, overlay, 215, 225, 235, 255);
        emitBox(poseStack, iron, 0.675F, 1.24F - electrodeDrop + jitter, 0.395F, 0.825F, 1.29F - electrodeDrop + jitter, 0.545F, light, overlay, 215, 225, 235, 255);

        // 2. Water-cooled copper electrode clamp rings riding along with the descending electrodes
        VertexConsumer copper = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_COPPER));
        emitBox(poseStack, copper, 0.16F, 1.48F - electrodeDrop, 0.38F, 0.34F, 1.56F - electrodeDrop, 0.56F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, copper, 0.41F, 1.48F - electrodeDrop, 0.50F, 0.59F, 1.56F - electrodeDrop, 0.68F, light, overlay, 255, 255, 255, 255);
        emitBox(poseStack, copper, 0.66F, 1.48F - electrodeDrop, 0.38F, 0.84F, 1.56F - electrodeDrop, 0.56F, light, overlay, 255, 255, 255, 255);

        // 3. Switchgear Live Status Beacon Strip on upper-left cabinet front face (z=4.2px -> 0.2625, proud at 0.24..0.262)
        //    Smelting = bright cyan-emerald, Ready (ARC ON) = warm amber, Standby (ARC OFF) = dim coral
        VertexConsumer beacon = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_MOLTEN));
        int br = smelting ? 72 : (leverOn ? 245 : 195);
        int bg = smelting ? 235 : (leverOn ? 175 : 58);
        int bb = smelting ? 210 : (leverOn ? 52 : 58);
        int beaconLight = (smelting || leverOn) ? LightTexture.FULL_BRIGHT : light;
        emitBox(poseStack, beacon, -0.82F, 1.24F, 0.235F, -0.43F, 1.31F, 0.262F, beaconLight, overlay, br, bg, bb, 255);

        // 3b. Active safety strobe pulse halo on switchgear roof beacon & twin visor warning lamps
        if (smelting) {
            float strobe = 0.62F + 0.38F * Mth.sin(phase * 11.0F);
            int sr = (int) (255 * strobe);
            int sg = (int) (185 * strobe);
            int sb = (int) (45 * strobe);
            emitBox(poseStack, beacon, -0.825F, 1.47F, 0.35F, -0.738F, 1.535F, 0.438F, LightTexture.FULL_BRIGHT, overlay, sr, sg, sb, 255);
            emitBox(poseStack, beacon, -0.036F, 1.715F, 0.215F, 0.036F, 1.78F, 0.273F, LightTexture.FULL_BRIGHT, overlay, sr, sg, sb, 255);
            emitBox(poseStack, beacon, 0.964F, 1.715F, 0.215F, 1.036F, 1.78F, 0.273F, LightTexture.FULL_BRIGHT, overlay, sr, sg, sb, 255);
        } else if (leverOn && be.getClientEnergySnapshot() >= IndustrialArcFurnaceBlockEntity.ENERGY_PER_TICK) {
            // Subtle steady armed standby glow on switchgear roof beacon (dark when off/unpowered)
            VertexConsumer standbyVc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX_AMBER));
            IndustrialMultiblockRenderHelper.drawBox(poseStack, standbyVc,
                    -0.825F, 1.47F, 0.35F, -0.738F, 1.535F, 0.438F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.72F, 0.20F, 0.26F);
            beacon = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX_MOLTEN));
        }

        // 4. Physical Solid Ingots/Dopants on the Crucible Hearth when NOT processing;
        //    Incandescent Molten Alloy Bath & White-Hot Tips ONLY appear once active smelting starts!
        if (!smelting) {
            renderCrucibleChargeItems(itemRenderer, be, poseStack, buffers, light, overlay);
        } else {
            float bathY = 0.64F + Mth.sin(phase * 3.0F) * 0.014F;
            emitBox(poseStack, beacon, 0.11F, 0.48F, 0.36F, 0.89F, bathY, 1.01F, LightTexture.FULL_BRIGHT, overlay, 255, 255, 255, 255);
            // Bright central molten convection core ripple
            emitBox(poseStack, beacon, 0.22F, bathY, 0.44F, 0.78F, bathY + 0.014F, 0.86F,
                    LightTexture.FULL_BRIGHT, overlay, 255, 245, 200, 255);
            // Warm orange-red thermal glow transition band above each white-hot electrode tip
            emitBox(poseStack, beacon, 0.186F, 1.06F - electrodeDrop + jitter, 0.406F, 0.314F, 1.13F - electrodeDrop + jitter, 0.534F,
                    LightTexture.FULL_BRIGHT, overlay, 245, 118, 42, 255);
            emitBox(poseStack, beacon, 0.436F, 1.04F - electrodeDrop - jitter, 0.526F, 0.564F, 1.11F - electrodeDrop - jitter, 0.654F,
                    LightTexture.FULL_BRIGHT, overlay, 245, 118, 42, 255);
            emitBox(poseStack, beacon, 0.686F, 1.06F - electrodeDrop + jitter, 0.406F, 0.814F, 1.13F - electrodeDrop + jitter, 0.534F,
                    LightTexture.FULL_BRIGHT, overlay, 245, 118, 42, 255);
            // Glowing white-hot incandescent tips at the bottom of the 3 graphite electrodes
            emitBox(poseStack, beacon, 0.185F, 0.98F - electrodeDrop + jitter, 0.405F, 0.315F, 1.06F - electrodeDrop + jitter, 0.535F,
                    LightTexture.FULL_BRIGHT, overlay, 255, 240, 190, 255);
            emitBox(poseStack, beacon, 0.435F, 0.96F - electrodeDrop - jitter, 0.525F, 0.565F, 1.04F - electrodeDrop - jitter, 0.655F,
                    LightTexture.FULL_BRIGHT, overlay, 255, 240, 190, 255);
            emitBox(poseStack, beacon, 0.685F, 0.98F - electrodeDrop + jitter, 0.405F, 0.815F, 1.06F - electrodeDrop + jitter, 0.535F,
                    LightTexture.FULL_BRIGHT, overlay, 255, 240, 190, 255);
        }

        // 4b. Finished cast alloy ingots resting on the right-wing steel discharge conveyor rollers
        ItemStack outputStack = be.getClientOutputStack();
        if (!outputStack.isEmpty()) {
            renderFlatItemPile(itemRenderer, outputStack, be, poseStack, buffers, light, overlay,
                    1.54F, 0.425F, 0.30F, 0.40F, Math.min(3, outputStack.getCount()), 90.0F);
        }

        // 5. Three Double-Sided Volumetric Electric Plasma Arcs (Sodium/Iris-safe)
        if (smelting) {
            VertexConsumer lightning = buffers.getBuffer(RenderType.lightning());
            float flicker = 0.78F + 0.22F * Mth.sin(phase * 17.0F);
            emitVolumetricArc(poseStack, lightning, 0.25F, 0.64F, 0.47F, 0.34F, 0.85F * flicker, 0.92F * flicker, 1.0F);
            emitVolumetricArc(poseStack, lightning, 0.50F, 0.64F, 0.59F, 0.36F, 1.0F * flicker, 0.80F * flicker, 0.42F);
            emitVolumetricArc(poseStack, lightning, 0.75F, 0.64F, 0.47F, 0.34F, 0.85F * flicker, 0.92F * flicker, 1.0F);
        }

        // 6. Articulated Canted Blast-Glass Splash Visor pivoting smoothly UPWARD (+22.5 deg -> +85 deg) on menu open!
        //    Pivot = top visor hinge bar (8.0, 25.2, 3.4) px = (0.50, 1.575, 0.2125) b.
        poseStack.pushPose();
        poseStack.translate(0.50F, 1.575F, 0.2125F);
        poseStack.mulPose(Axis.XP.rotationDegrees(22.5F + 62.5F * openT));
        float px = 1.0F / 16.0F;
        VertexConsumer visorIron = buffers.getBuffer(RenderType.entitySolid(TEX_IRON));
        // Left & right armored side ribs + slim bottom stiffener rail
        IndustrialMultiblockRenderHelper.drawBox(poseStack, visorIron,
                (-8.4F) * px, (-6.0F) * px, (-1.2F) * px, (-7.6F) * px, 0.0F, 0.0F,
                light, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, visorIron,
                (7.6F) * px, (-6.0F) * px, (-1.2F) * px, (8.4F) * px, 0.0F, 0.0F,
                light, 1.0F, 1.0F, 1.0F, 1.0F);
        IndustrialMultiblockRenderHelper.drawBox(poseStack, visorIron,
                (-8.4F) * px, (-6.4F) * px, (-1.3F) * px, (8.4F) * px, (-5.8F) * px, (0.1F) * px,
                light, 1.0F, 1.0F, 1.0F, 1.0F);
        // Clear reinforced blast-glass visor pane drawn LAST for crisp translucency over crucible & arcs!
        VertexConsumer visorGlass = buffers.getBuffer(RenderType.entityTranslucent(IndustrialMultiblockRenderHelper.TEX_GLASS));
        IndustrialMultiblockRenderHelper.drawBox(poseStack, visorGlass,
                (-7.6F) * px, (-5.8F) * px, (-1.1F) * px, (7.6F) * px, 0.0F, (-0.1F) * px,
                smelting ? LightTexture.FULL_BRIGHT : light, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    /**
     * Renders solid loaded base ingots and dopants physically lying on the firebrick crucible hearth
     * before the electric arc ignites and melts them into liquid metal.
     */
    private static void renderCrucibleChargeItems(
            @NotNull ItemRenderer itemRenderer,
            @NotNull IndustrialArcFurnaceBlockEntity be,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        ItemStack baseA = be.getClientBaseAStack();
        ItemStack baseB = be.getClientBaseBStack();
        ItemStack dopant = be.getClientDopantStack();

        if (!baseA.isEmpty()) {
            int layers = Math.min(4, Math.max(1, (baseA.getCount() + 1) / 2));
            renderFlatItemPile(itemRenderer, baseA, be, poseStack, buffers, light, overlay,
                    0.34F, 0.495F, 0.66F, 0.42F, layers, 16.0F);
        }
        if (!baseB.isEmpty()) {
            int layers = Math.min(4, Math.max(1, (baseB.getCount() + 1) / 2));
            renderFlatItemPile(itemRenderer, baseB, be, poseStack, buffers, light, overlay,
                    0.66F, 0.495F, 0.68F, 0.42F, layers, -18.0F);
        }
        if (!dopant.isEmpty()) {
            int layers = Math.min(3, dopant.getCount());
            renderFlatItemPile(itemRenderer, dopant, be, poseStack, buffers, light, overlay,
                    0.50F, 0.505F, 0.49F, 0.34F, layers, 42.0F);
        }
    }

    private static void renderFlatItemPile(
            @NotNull ItemRenderer itemRenderer,
            @NotNull ItemStack stack,
            @NotNull IndustrialArcFurnaceBlockEntity be,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffers,
            int light,
            int overlay,
            float cx,
            float baseY,
            float cz,
            float scale,
            int layers,
            float baseYawDeg
    ) {
        for (int i = 0; i < layers; i++) {
            poseStack.pushPose();
            float jitterX = ((i % 2) == 0 ? -0.015F : 0.015F) * i;
            float jitterZ = ((i % 3) - 1) * 0.012F;
            poseStack.translate(cx + jitterX, baseY + i * 0.036F, cz + jitterZ);
            poseStack.mulPose(Axis.YP.rotationDegrees(baseYawDeg + i * 19.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(scale, scale, scale);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, poseStack, buffers, be.getLevel(), 0);
            poseStack.popPose();
        }
    }

    /**
     * Emits 32 vertices (2 perpendicular crossed quads, double-sided winding) for a Sodium/Iris-safe
     * volumetric electric arc on {@link RenderType#lightning()}.
     */
    private static void emitVolumetricArc(
            @NotNull PoseStack poseStack,
            @NotNull VertexConsumer vc,
            float cx,
            float y0,
            float cz,
            float height,
            float r,
            float g,
            float b
    ) {
        PoseStack.Pose pose = poseStack.last();
        float hw = 0.055F;
        float y1 = y0 + height;
        float a = 0.85F;
        // Plane 1 (XY) front & back
        vc.addVertex(pose, cx - hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx - hw, y1, cz).setColor(r, g, b, a);

        vc.addVertex(pose, cx - hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y1, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx + hw, y0, cz).setColor(r, g, b, a);
        vc.addVertex(pose, cx - hw, y0, cz).setColor(r, g, b, a);

        // Plane 2 (ZY) front & back
        vc.addVertex(pose, cx, y0, cz - hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz - hw).setColor(r, g, b, a);

        vc.addVertex(pose, cx, y1, cz - hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y1, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz + hw).setColor(r, g, b, a);
        vc.addVertex(pose, cx, y0, cz - hw).setColor(r, g, b, a);
    }

    private static float smoothStep(float t, float edge0, float edge1) {
        float x = Mth.clamp((t - edge0) / Math.max(0.001F, edge1 - edge0), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static void emitBox(
            PoseStack poseStack, VertexConsumer vc,
            float x0, float y0, float z0, float x1, float y1, float z1,
            int light, int overlay, int r, int g, int b, int a
    ) {
        PoseStack.Pose p = poseStack.last();
        // Top (+Y)
        quad(vc, p, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, a, light, overlay, 0, 1, 0);
        // Bottom (-Y)
        quad(vc, p, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, (int) (r * 0.72F), (int) (g * 0.72F), (int) (b * 0.72F), a, light, overlay, 0, -1, 0);
        // North (-Z)
        quad(vc, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, (int) (r * 0.90F), (int) (g * 0.90F), (int) (b * 0.90F), a, light, overlay, 0, 0, -1);
        // South (+Z)
        quad(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, (int) (r * 0.88F), (int) (g * 0.88F), (int) (b * 0.88F), a, light, overlay, 0, 0, 1);
        // West (-X)
        quad(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), a, light, overlay, -1, 0, 0);
        // East (+X)
        quad(vc, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), a, light, overlay, 1, 0, 0);
    }

    private static void quad(
            VertexConsumer vc, PoseStack.Pose p,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3,
            int r, int g, int b, int a, int light, int overlay,
            float nx, float ny, float nz
    ) {
        vc.addVertex(p, x0, y0, z0).setColor(r, g, b, a).setUv(0, 0).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x1, y1, z1).setColor(r, g, b, a).setUv(1, 0).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(r, g, b, a).setUv(1, 1).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(r, g, b, a).setUv(0, 1).setOverlay(overlay).setLight(light).setNormal(p, nx, ny, nz);
    }
}
