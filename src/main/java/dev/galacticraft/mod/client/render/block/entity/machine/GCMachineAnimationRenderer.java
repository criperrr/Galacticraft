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

package dev.galacticraft.mod.client.render.block.entity.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.AnimCuboid;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.AnimDef;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.MachineAnimSpec;
import dev.galacticraft.mod.content.block.machine.CoalGeneratorBlock;
import dev.galacticraft.mod.content.block.machine.CompressorBlock;
import dev.galacticraft.mod.content.block.machine.FoodCannerBlock;
import dev.galacticraft.mod.content.block.machine.FuelLoaderBlock;
import dev.galacticraft.mod.content.block.machine.ResourceStorageBlock;
import dev.galacticraft.mod.content.block.machine.VehiclePartFabricatorBlock;
import dev.galacticraft.mod.content.block.platform.HangarTerminalBlock;
import dev.galacticraft.mod.content.block.platform.LandingPadTerminalBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.station.DockingPortBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Unified, zero-allocation, Sodium 0.6 / Iris / ImmediatelyFast-safe 60 FPS kinematic
 * {@link BlockEntityRenderer} for all Galacticraft 5 v4 3D machines.
 * <p>
 * Implements all 30 kinematic animation types from the approved v4 3D catalog with exact 1:1
 * coordinate, rotation, color, emissive, translucency, and 16x16 Jappa texture-atlas parity.
 */
@Environment(EnvType.CLIENT)
public class GCMachineAnimationRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    public static final ResourceLocation ATLAS_TEX = Constant.id("textures/entity/machine_v4_atlas.png");
    private static final float STEP_U = 1.0F / 8.0F;
    private static final float STEP_V = 1.0F / 4.0F;
    private static final float INV_16 = 1.0F / 16.0F;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final long TIME_WRAP_TICKS = 72_000L; // 1-hour wrap avoids float precision drift
    public static final Quaternionf ROT_EAST = Axis.YP.rotationDegrees(-90.0F);
    public static final Quaternionf ROT_SOUTH = Axis.YP.rotationDegrees(180.0F);
    public static final Quaternionf ROT_WEST = Axis.YP.rotationDegrees(90.0F);

    // Pre-allocated single render-thread scratch state -> ZERO heap allocations per frame.
    private static final EvalScratch SCRATCH = new EvalScratch();
    private static final java.util.IdentityHashMap<net.minecraft.world.level.block.Block, @Nullable MachineAnimSpec> SPEC_CACHE = new java.util.IdentityHashMap<>();
    private static int[] translucentIndices = new int[32];

    public static void clearSpecCache() {
        SPEC_CACHE.clear();
    }

    private static @Nullable MachineAnimSpec getCachedSpec(net.minecraft.world.level.block.Block block) {
        if (SPEC_CACHE.containsKey(block)) {
            return SPEC_CACHE.get(block);
        }
        String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
        MachineAnimSpec spec = GCMachineAnimRegistry.INSTANCE.get(id);
        SPEC_CACHE.put(block, spec);
        return spec;
    }

    public GCMachineAnimationRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        renderBlockEntityAnimatedParts(blockEntity, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public boolean shouldRenderOffScreen(T blockEntity) {
        MachineAnimSpec spec = getCachedSpec(blockEntity.getBlockState().getBlock());
        return spec != null && spec.isMultiblock();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    /**
     * Reusable entry point called both by {@link GCMachineAnimationRenderer} directly and by
     * specialized BERs ({@code BubbleDistributorRenderer}, {@code GravityNormalizerRenderer},
     * {@code HangarTerminalBlockEntityRenderer}, {@code LandingPadTerminalBlockEntityRenderer})
     * so every machine gets its approved v4 60 FPS animated sub-parts alongside special world effects.
     */
    public static void renderBlockEntityAnimatedParts(
            BlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        BlockState state = blockEntity.getBlockState();
        if (state.hasProperty(VehiclePartFabricatorBlock.PART)
                && state.getValue(VehiclePartFabricatorBlock.PART) == BedPart.HEAD) {
            return;
        }
        MachineAnimSpec spec = getCachedSpec(state.getBlock());
        if (spec == null || spec.cuboids().length == 0 || spec.fullBer() || spec.solarUpper()) {
            return;
        }

        String machineState = resolveMachineState(state, spec);
        if (!spec.alwaysAnimate() && ("idle".equals(machineState) || "empty".equals(machineState) || "can".equals(machineState))) {
            // Idle/empty/can rest poses are baked 100% statically into JSON chunk VBOs -> 0 BER cost!
            return;
        }

        int stage = resolveStage(state);
        Direction facing = resolveFacing(state);
        float tSec = computeTimeSeconds(blockEntity.getLevel(), partialTick);
        boolean animateNow = !"idle".equals(machineState) && !"empty".equals(machineState);

        poseStack.pushPose();
        if (spec.dimX() == 2 && spec.dimZ() == 2) {
            // 2x2x2 Astro Miner Base always occupies positive [0..2, 0..2, 0..2] world cells and rotates around (1, 0, 1)
            applyHorizontalFacingAround(poseStack, facing, 1.0F, 1.0F);
        } else {
            applyHorizontalFacing(poseStack, facing);
        }
        renderSpecCuboids(spec, machineState, stage, tSec, animateNow, poseStack, bufferSource, packedLight, 0.0F, false);
        poseStack.popPose();
    }

    /**
     * Renders all cuboids of a {@link MachineAnimSpec} (used by the unified machine BER, the
     * 3x3x3 {@code Helium3FusionReactorRenderer}, and the 3x3x3 {@code SolarPanelBlockEntityRenderer}).
     */
    public static void renderSpecCuboids(
            MachineAnimSpec spec,
            String machineState,
            int stage,
            float tSec,
            boolean animate,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float solarTiltOverrideDeg,
            boolean useSolarTiltOverride
    ) {
        renderSpecCuboidsWithSolarWear(
                spec, machineState, stage, tSec, animate,
                poseStack, bufferSource, packedLight,
                solarTiltOverrideDeg, useSolarTiltOverride, null
        );
    }

    /**
     * Variant of {@link #renderSpecCuboids} supporting per-cell 3x3 solar wafer visibility and wear tinting
     * ({@code -1} = empty bay omitted so backing frame is exposed; {@code 0..14} = critical charred;
     * {@code 15..49} = worn weathered amber; {@code 50..100} = nominal sapphire). Zero allocations.
     */
    public static void renderSpecCuboidsWithSolarWear(
            MachineAnimSpec spec,
            String machineState,
            int stage,
            float tSec,
            boolean animate,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float solarTiltOverrideDeg,
            boolean useSolarTiltOverride,
            byte @Nullable [] solarCellStates
    ) {
        AnimCuboid[] cuboids = spec.cuboids();
        int translucentCount = 0;
        boolean hasSolarWear = solarCellStates != null && solarCellStates.length > 0;

        // Pass 1: Opaque cuboids (record translucent indices to avoid re-evaluating opaque cuboids in Pass 2)
        VertexConsumer opaqueConsumer = null;
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i < cuboids.length; i++) {
            AnimCuboid c = cuboids[i];
            if (!c.isVisible(machineState, stage)) {
                continue;
            }
            if (!evaluateCuboid(c, machineState, tSec, animate, solarTiltOverrideDeg, useSolarTiltOverride, SCRATCH)) {
                continue;
            }
            if (hasSolarWear && !applySolarCellWearVisual(c, solarCellStates, SCRATCH)) {
                continue;
            }
            if (SCRATCH.alpha < 0.99F) {
                if (translucentCount >= translucentIndices.length) {
                    translucentIndices = java.util.Arrays.copyOf(translucentIndices, translucentIndices.length * 2);
                }
                translucentIndices[translucentCount++] = i;
                continue;
            }
            if (opaqueConsumer == null) {
                opaqueConsumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(ATLAS_TEX));
            }
            emitEvaluatedBox(pose, opaqueConsumer, SCRATCH, SCRATCH.emissive ? LightTexture.FULL_BRIGHT : packedLight);
        }

        // Pass 2: Translucent cuboids (borosilicate glass, plasma, air wisps, holograms, UV beams)
        if (translucentCount > 0) {
            VertexConsumer transConsumer = bufferSource.getBuffer(dev.galacticraft.mod.client.model.GCRenderTypes.entityTranslucentNoDepthWrite(ATLAS_TEX));
            for (int t = 0; t < translucentCount; t++) {
                AnimCuboid c = cuboids[translucentIndices[t]];
                if (!evaluateCuboid(c, machineState, tSec, animate, solarTiltOverrideDeg, useSolarTiltOverride, SCRATCH)) {
                    continue;
                }
                if (hasSolarWear && !applySolarCellWearVisual(c, solarCellStates, SCRATCH)) {
                    continue;
                }
                emitEvaluatedBox(pose, transConsumer, SCRATCH, SCRATCH.emissive ? LightTexture.FULL_BRIGHT : packedLight);
            }
        }
    }

    /**
     * Maps photovoltaic wafer and busbar cuboids of solar panels onto their 3x3 logical cell index.
     *
     * @return {@code false} when the cell is empty and must be omitted from rendering
     */
    private static boolean applySolarCellWearVisual(AnimCuboid c, byte[] cellStates, EvalScratch scratch) {
        if (c.fy() < 35.40F || c.ty() > 36.85F) {
            return true;
        }
        boolean isWafer = c.tileX() == 1 && c.tileY() == 1;
        boolean isBusbar = c.tileX() == 0 && c.tileY() == 0 && c.r() > 0.60F && c.g() > 0.70F && c.b() > 0.80F;
        if (!isWafer && !isBusbar) {
            return true;
        }
        byte cellIntegrity;
        if (cellStates.length == 1) {
            cellIntegrity = cellStates[0];
        } else {
            float cx = (c.fx() + c.tx()) * 0.5F;
            float cz = (c.fz() + c.tz()) * 0.5F;
            // Maps both Basic 3x3 (-6.7, 7.5, 21.7) and Advanced split dual-wing (-9.5, -1.4, 17.3, 25.4) across all 3 columns (0..2)
            int col = cx < -3.0F ? 0 : (cx > 19.0F ? 2 : 1);
            int row = Mth.clamp((int) Math.floor((cz + 13.0F) / 14.0F), 0, 2);
            int idx = Math.min(row * 3 + col, cellStates.length - 1);
            cellIntegrity = cellStates[idx];
        }
        if (cellIntegrity < 0) {
            // Empty bay in HARDCORE: omit wafer + busbars to expose the dark chassis frame
            return false;
        }
        if (isWafer) {
            if (cellIntegrity < 20) {
                // CRITICAL (<20%): charred dark crimson-slate dead cell
                scratch.r = 0.28F;
                scratch.g = 0.16F;
                scratch.b = 0.18F;
            } else if (cellIntegrity < 60) {
                // WORN (20-59%): dulled weathered amber-blue cell
                scratch.r = Math.min(1.0F, scratch.r * 1.45F + 0.16F);
                scratch.g = scratch.g * 0.86F;
                scratch.b = scratch.b * 0.52F;
            }
        } else if (cellIntegrity < 20) {
            scratch.r *= 0.45F;
            scratch.g *= 0.45F;
            scratch.b *= 0.45F;
        }
        return true;
    }

    public static float computeTimeSeconds(@Nullable Level level, float partialTick) {
        if (level == null) {
            return 0.0F;
        }
        long wrappedTicks = Math.floorMod(level.getGameTime(), TIME_WRAP_TICKS);
        return (wrappedTicks + partialTick) / 20.0F;
    }

    public static void applyHorizontalFacing(PoseStack poseStack, Direction facing) {
        applyHorizontalFacingAround(poseStack, facing, 0.5F, 0.5F);
    }

    public static void applyHorizontalFacingAround(PoseStack poseStack, Direction facing, float pivotX, float pivotZ) {
        Quaternionf rot = switch (facing) {
            case EAST -> ROT_EAST;
            case SOUTH -> ROT_SOUTH;
            case WEST -> ROT_WEST;
            default -> null;
        };
        if (rot != null) {
            poseStack.translate(pivotX, 0.0F, pivotZ);
            poseStack.mulPose(rot);
            poseStack.translate(-pivotX, 0.0F, -pivotZ);
        }
    }

    private static Direction resolveFacing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        return Direction.NORTH;
    }

    private static int resolveStage(BlockState state) {
        if (state.hasProperty(FuelLoaderBlock.AMOUNT)) {
            return state.getValue(FuelLoaderBlock.AMOUNT);
        }
        if (state.hasProperty(ResourceStorageBlock.AMOUNT)) {
            return state.getValue(ResourceStorageBlock.AMOUNT);
        }
        return -1;
    }

    private static String resolveMachineState(BlockState state, MachineAnimSpec spec) {
        if (state.hasProperty(CryogenicChamberBlock.OCCUPIED)) {
            return state.getValue(CryogenicChamberBlock.OCCUPIED) ? "active" : "idle";
        }
        if (spec.alwaysAnimate()) {
            return spec.defaultState();
        }
        if (state.hasProperty(CoalGeneratorBlock.LIT) && state.hasProperty(CoalGeneratorBlock.HOT)) {
            boolean lit = state.getValue(CoalGeneratorBlock.LIT);
            boolean hot = state.getValue(CoalGeneratorBlock.HOT);
            if (lit && hot) {
                return "active";
            }
            if (lit) {
                return "warming";
            }
            if (hot) {
                return "cooling";
            }
            return "idle";
        }
        if (state.hasProperty(CompressorBlock.LIT) && state.hasProperty(MachineBlock.ACTIVE)) {
            boolean active = state.getValue(MachineBlock.ACTIVE);
            boolean lit = state.getValue(CompressorBlock.LIT);
            if (active && lit) {
                return "active";
            }
            if (lit) {
                return "lit";
            }
            return "idle";
        }
        if (state.hasProperty(FoodCannerBlock.CAN) && state.hasProperty(MachineBlock.ACTIVE)) {
            boolean active = state.getValue(MachineBlock.ACTIVE);
            boolean can = state.getValue(FoodCannerBlock.CAN);
            if (active && can) {
                return "active";
            }
            return can ? "can" : "empty";
        }
        if (state.hasProperty(DockingPortBlock.STATUS)) {
            return switch (state.getValue(DockingPortBlock.STATUS)) {
                case DOCKED -> "docked";
                case APPROACHING -> "approaching";
                case IDLE -> "idle";
            };
        }
        if (state.hasProperty(FuelLoaderBlock.CONNECTED)) {
            boolean active = (state.hasProperty(MachineBlock.ACTIVE) && state.getValue(MachineBlock.ACTIVE))
                    || state.getValue(FuelLoaderBlock.CONNECTED);
            return active ? "active" : "idle";
        }
        if (state.hasProperty(ResourceStorageBlock.AMOUNT)) {
            return state.getValue(ResourceStorageBlock.AMOUNT) > 0 ? "active" : "idle";
        }
        if (state.hasProperty(HangarTerminalBlock.ACTIVE)) {
            return state.getValue(HangarTerminalBlock.ACTIVE) ? "active" : "idle";
        }
        if (state.hasProperty(LandingPadTerminalBlock.ACTIVE)) {
            return state.getValue(LandingPadTerminalBlock.ACTIVE) ? "active" : "idle";
        }
        if (state.hasProperty(MachineBlock.ACTIVE)) {
            return state.getValue(MachineBlock.ACTIVE) ? "active" : "idle";
        }
        return "idle";
    }

    private static float pressCycleY(float u) {
        if (u < 0.28F) {
            return 0.0F;
        }
        if (u < 0.44F) {
            float p = (u - 0.28F) / 0.16F;
            return p * p;
        }
        if (u < 0.56F) {
            return 1.0F;
        }
        if (u < 0.72F) {
            return 1.0F - (u - 0.56F) / 0.16F;
        }
        return 0.0F;
    }

    private static float smoothstep(float p) {
        return p * p * (3.0F - 2.0F * p);
    }

    private static float c1Decel(float p, float k) {
        return k * p + (3.0F - 2.0F * k) * p * p + (k - 2.0F) * p * p * p;
    }

    private static float frac(float v) {
        float r = v - (float) Math.floor(v);
        return r < 0.0F ? r + 1.0F : r;
    }

    /**
     * Exact 1:1 port of {@code applyElementAnimation()} from {@code scripts/generate_machine_3d_catalog.py}.
     * Writes evaluated cuboid geometry into {@code out} without allocating a single object.
     *
     * @return {@code false} if the cuboid is hidden/clipped on this frame.
     */
    private static boolean evaluateCuboid(
            AnimCuboid el,
            String mState,
            float tSec,
            boolean animate,
            float solarTiltOverrideDeg,
            boolean useSolarTiltOverride,
            EvalScratch out
    ) {
        out.from[0] = el.fx();
        out.from[1] = el.fy();
        out.from[2] = el.fz();
        out.to[0] = el.tx();
        out.to[1] = el.ty();
        out.to[2] = el.tz();
        out.r = el.r();
        out.g = el.g();
        out.b = el.b();
        out.alpha = el.alpha();
        out.emissive = el.emissive();
        out.bright = 1.0F;
        out.tileX = el.tileX();
        out.tileY = el.tileY();
        out.hasRot = el.hasRot();
        out.rotAxis = el.rotAxis();
        out.rotAngle = el.rotAngle();
        out.rotOrigin[0] = el.rotOx();
        out.rotOrigin[1] = el.rotOy();
        out.rotOrigin[2] = el.rotOz();

        AnimDef a = el.anim();
        if (useSolarTiltOverride && a != null && a.type() == GCMachineAnimRegistry.AnimType.OSCILLATE_ROT && a.axis() == 0) {
            out.hasRot = true;
            out.rotAxis = 0;
            out.rotAngle = solarTiltOverrideDeg;
            out.rotOrigin[0] = a.hasOrigin() ? a.ox() : (out.from[0] + out.to[0]) * 0.5F;
            out.rotOrigin[1] = a.hasOrigin() ? a.oy() : (out.from[1] + out.to[1]) * 0.5F;
            out.rotOrigin[2] = a.hasOrigin() ? a.oz() : (out.from[2] + out.to[2]) * 0.5F;
            return true;
        }

        if (!animate || a == null || "idle".equals(mState) || "empty".equals(mState)) {
            return true;
        }

        float t = tSec * 0.45F * TWO_PI;

        switch (a.type()) {
            case SPIN -> {
                float baseAng = out.hasRot ? out.rotAngle : 0.0F;
                float spd = a.speed() != 0.0F ? a.speed() : 150.0F;
                out.hasRot = true;
                out.rotAxis = a.axis();
                out.rotAngle = baseAng + tSec * spd;
                out.rotOrigin[0] = a.hasOrigin() ? a.ox() : (out.from[0] + out.to[0]) * 0.5F;
                out.rotOrigin[1] = a.hasOrigin() ? a.oy() : (out.from[1] + out.to[1]) * 0.5F;
                out.rotOrigin[2] = a.hasOrigin() ? a.oz() : (out.from[2] + out.to[2]) * 0.5F;
            }
            case OSCILLATE_ROT -> {
                float fq = a.freq() != 0.0F ? a.freq() : 1.0F;
                float amp = a.amp() != 0.0F ? a.amp() : 15.0F;
                out.hasRot = true;
                out.rotAxis = a.axis();
                out.rotAngle = a.base() + Mth.sin(t * fq + a.phase()) * amp;
                out.rotOrigin[0] = a.hasOrigin() ? a.ox() : (out.from[0] + out.to[0]) * 0.5F;
                out.rotOrigin[1] = a.hasOrigin() ? a.oy() : (out.from[1] + out.to[1]) * 0.5F;
                out.rotOrigin[2] = a.hasOrigin() ? a.oz() : (out.from[2] + out.to[2]) * 0.5F;
            }
            case TRANSLATE_OSC -> {
                int ax = a.axis();
                float fq = a.freq() != 0.0F ? a.freq() : 1.0F;
                float amp = a.amp() != 0.0F ? a.amp() : 1.0F;
                float d = Mth.sin(t * fq + a.phase()) * amp;
                out.from[ax] += d;
                out.to[ax] += d;
                if (out.hasRot) {
                    out.rotOrigin[ax] += d;
                }
            }
            case PISTON_HEAD -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.34F;
                float u = frac(tSec * rate + a.phase());
                float stroke = "sine".equals(a.strA())
                        ? (0.5F + 0.5F * Mth.sin(t * (a.freq() != 0.0F ? a.freq() : 1.6F) + a.phase()))
                        : pressCycleY(u);
                float dy = -stroke * (a.drop() != 0.0F ? a.drop() : 2.1F);
                out.from[1] += dy;
                out.to[1] += dy;
            }
            case PISTON_ROD -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.34F;
                float u = frac(tSec * rate + a.phase());
                float stroke = "sine".equals(a.strA())
                        ? (0.5F + 0.5F * Mth.sin(t * (a.freq() != 0.0F ? a.freq() : 1.6F) + a.phase()))
                        : pressCycleY(u);
                float dy = -stroke * (a.drop() != 0.0F ? a.drop() : 2.1F);
                if ("bottom".equals(a.strA())) {
                    out.to[1] += dy;
                } else {
                    out.from[1] += dy;
                }
            }
            case PRESS_SPARK -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.34F;
                float u = frac(tSec * rate);
                if (u < 0.41F || u > 0.58F) {
                    return false;
                }
                float jitter = Mth.sin(tSec * 45.0F + a.idx() * 2.1F) * 0.25F;
                out.from[0] += jitter;
                out.to[0] += jitter;
            }
            case PRESS_WORKPIECE -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.34F;
                float u = frac(tSec * rate + a.phase());
                float xStart = a.p0(), xMid = a.p1(), xEnd = a.p2();
                float dir = xMid >= xStart ? 1.0F : -1.0F;
                float xMinClip = a.p3(), xMaxClip = a.p4();
                float hRaw = a.p5(), hFlat = a.p6(), wRaw = a.p7(), wFlat = a.p8(), yBase = a.p9();
                float cx, h, w;
                if ("next".equals(a.strA())) {
                    if (u < 0.72F) {
                        return false;
                    }
                    float p = (u - 0.72F) / 0.28F;
                    cx = xStart - dir * 1.9F + p * dir * 1.9F;
                    h = hRaw;
                    w = wRaw;
                } else if (u < 0.28F) {
                    cx = xStart + smoothstep(u / 0.28F) * (xMid - xStart);
                    h = hRaw;
                    w = wRaw;
                } else if (u < 0.44F) {
                    float p = (u - 0.28F) / 0.16F;
                    float sq = p * p;
                    cx = xMid;
                    h = hRaw + (hFlat - hRaw) * sq;
                    w = wRaw + (wFlat - wRaw) * sq;
                } else if (u < 0.72F) {
                    cx = xMid;
                    h = hFlat;
                    w = wFlat;
                    if (u < 0.62F && a.colorRgb() >= 0) {
                        setRgb(out, a.colorRgb());
                        out.emissive = true;
                    }
                } else {
                    float p = (u - 0.72F) / 0.28F;
                    cx = xMid + p * ((xEnd + dir * 2.1F) - xMid);
                    h = hFlat;
                    w = wFlat;
                }
                float f0 = Math.max(xMinClip, cx - w * 0.5F);
                float t0 = Math.min(xMaxClip, cx + w * 0.5F);
                if (t0 - f0 < 0.08F) {
                    return false;
                }
                out.from[0] = f0;
                out.to[0] = t0;
                out.from[1] = yBase;
                out.to[1] = yBase + h;
            }
            case CANNER_CAN -> {
                float u = frac(tSec * 0.26F);
                float xStart = a.p0(), xMid = a.p1(), xEnd = a.p2();
                float dir = xMid >= xStart ? 1.0F : -1.0F;
                float xMinClip = a.p3(), xMaxClip = a.p4();
                String slot = a.strA();
                boolean isNext = "next".equals(slot) || "next_band".equals(slot) || "next_fill".equals(slot);
                float dNext = 2.6F;
                float dMain = Math.abs(xMid - xStart);
                if (dMain < 0.001F) {
                    dMain = 4.2F;
                }
                float cx;
                if (isNext) {
                    if (u < 0.78F) {
                        return false;
                    }
                    float p = (u - 0.78F) / 0.22F;
                    cx = xStart - dir * dNext + p * dir * dNext;
                } else if (u < 0.22F) {
                    cx = xStart + c1Decel(u / 0.22F, dNext / dMain) * (xMid - xStart);
                } else if (u < 0.78F) {
                    cx = xMid;
                } else {
                    float p = (u - 0.78F) / 0.22F;
                    float accel = p * p * (1.35F - 0.35F * p);
                    cx = xMid + accel * ((xEnd + dir * 2.5F) - xMid);
                }
                float halfW = (out.to[0] - out.from[0]) * 0.5F;
                float f0 = Math.max(xMinClip, cx - halfW);
                float t0 = Math.min(xMaxClip, cx + halfW);
                if (t0 - f0 < 0.08F) {
                    return false;
                }
                out.from[0] = f0;
                out.to[0] = t0;
                if ("fill".equals(slot) || "next_fill".equals(slot)) {
                    float fillPct = isNext ? 0.12F : (u < 0.22F ? 0.12F : (u < 0.42F ? 0.12F + 0.88F * smoothstep((u - 0.22F) / 0.20F) : 1.0F));
                    float fullH = out.to[1] - out.from[1];
                    out.to[1] = out.from[1] + Math.max(0.18F, fullH * fillPct);
                    if (!isNext && u >= 0.74F) {
                        setRgb(out, 0x3AD984);
                    }
                } else if ("band".equals(slot) || "next_band".equals(slot)) {
                    setRgb(out, isNext ? 0xF5A623 : (u >= 0.72F ? 0x3AD984 : (u >= 0.42F ? 0x38D9F5 : 0xF5A623)));
                } else if ("lid".equals(slot) && u < 0.68F) {
                    return false;
                }
            }
            case CANNER_PELLET -> {
                float u = frac(tSec * 0.26F);
                if (u < 0.22F || u >= 0.42F) {
                    return false;
                }
                float local = (u - 0.22F) / 0.20F;
                float startSlot = a.idx() * 0.22F;
                float dur = 0.52F;
                if (local < startSlot || local > startSlot + dur) {
                    return false;
                }
                float fl = (local - startSlot) / dur;
                float x = a.p0() + fl * (a.p1() - a.p0());
                float y = a.p2() - fl * fl * (a.p2() - a.p3());
                float hw = (out.to[0] - out.from[0]) * 0.5F;
                float hh = (out.to[1] - out.from[1]) * 0.5F;
                out.from[0] = x - hw;
                out.to[0] = x + hw;
                out.from[1] = y - hh;
                out.to[1] = y + hh;
            }
            case CANNER_UV -> {
                float u = frac(tSec * 0.26F);
                if (u < 0.42F || u >= 0.60F) {
                    return false;
                }
                float p = (u - 0.42F) / 0.18F;
                float env = Mth.sin(p * (float) Math.PI);
                float sweep = Mth.sin(p * TWO_PI) * 0.48F;
                out.from[0] += sweep;
                out.to[0] += sweep;
                out.alpha = Math.max(0.06F, (el.alpha() < 0.99F ? el.alpha() : 0.36F) * env);
            }
            case CANNER_PRESS -> {
                float u = frac(tSec * 0.26F);
                float stroke = 0.0F;
                if (u >= 0.60F && u < 0.69F) {
                    stroke = smoothstep((u - 0.60F) / 0.09F);
                } else if (u >= 0.69F && u < 0.78F) {
                    stroke = 1.0F - smoothstep((u - 0.69F) / 0.09F);
                }
                float dy = -stroke * (a.drop() != 0.0F ? a.drop() : 1.4F);
                if ("rod".equals(a.strA())) {
                    out.from[1] += dy;
                } else {
                    out.from[1] += dy;
                    out.to[1] += dy;
                }
            }
            case CONVEYOR_ITEM -> {
                int ax = a.axis() == 2 ? 2 : 0;
                float spd = a.speed() != 0.0F ? a.speed() : 0.28F;
                float u = frac(tSec * spd + a.phase());
                float pos = a.p0() + u * (a.p1() - a.p0());
                float half = (out.to[ax] - out.from[ax]) * 0.5F;
                out.from[ax] = pos - half;
                out.to[ax] = pos + half;
            }
            case FURNACE_CONVEYOR -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.22F;
                float u = frac(tSec * rate + a.phase());
                float xStart = a.p0(), xMid = a.p1(), xEnd = a.p2();
                float dir = xMid >= xStart ? 1.0F : -1.0F;
                float xMinClip = a.p3(), xMaxClip = a.p4();
                float cx;
                float heat = 0.0F;
                if ("next".equals(a.strA())) {
                    if (u < 0.74F) {
                        return false;
                    }
                    float p = (u - 0.74F) / 0.26F;
                    cx = xStart - dir * 2.0F + p * dir * 2.0F;
                } else if (u < 0.24F) {
                    cx = xStart + smoothstep(u / 0.24F) * (xMid - xStart);
                } else if (u < 0.74F) {
                    cx = xMid;
                    heat = (u - 0.24F) / 0.50F;
                } else {
                    float p = (u - 0.74F) / 0.26F;
                    cx = xMid + p * ((xEnd + dir * 2.2F) - xMid);
                    heat = 1.0F;
                }
                float hw = (out.to[0] - out.from[0]) * 0.5F;
                float f0 = Math.max(xMinClip, cx - hw);
                float t0 = Math.min(xMaxClip, cx + hw);
                if (t0 - f0 < 0.08F) {
                    return false;
                }
                out.from[0] = f0;
                out.to[0] = t0;
                if (heat > 0.75F) {
                    setRgb(out, 0xFFF0A8);
                    out.emissive = true;
                } else if (heat > 0.45F) {
                    setRgb(out, 0xF5A623);
                    out.emissive = true;
                } else if (heat > 0.18F) {
                    setRgb(out, 0xFF5B24);
                    out.emissive = true;
                }
            }
            case ARC_CONVEYOR_ITEM -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.20F;
                float u = frac(tSec * rate + a.phase());
                float yBelt = a.p0(), yCrucible = a.p1();
                float cx, cz, cy = yBelt, hot = 0.0F;
                if (u < 0.22F) {
                    float p = smoothstep(u / 0.22F);
                    cx = 13.4F + p * (8.0F - 13.4F);
                    cz = 3.2F;
                } else if (u < 0.38F) {
                    float p = smoothstep((u - 0.22F) / 0.16F);
                    cx = 8.0F;
                    cz = 3.2F + p * (6.8F - 3.2F);
                    cy = yBelt + Mth.sin(p * (float) Math.PI) * 1.1F;
                } else if (u < 0.66F) {
                    cx = 8.0F;
                    cz = 6.8F;
                    cy = yCrucible;
                    hot = (u - 0.38F) / 0.28F;
                } else if (u < 0.80F) {
                    float p = smoothstep((u - 0.66F) / 0.14F);
                    cx = 8.0F + p * (4.6F - 8.0F);
                    cz = 6.8F + p * (4.8F - 6.8F);
                    cy = yBelt + Mth.sin(p * (float) Math.PI) * 0.9F;
                    hot = 1.0F;
                } else {
                    float p = (u - 0.80F) / 0.20F;
                    cx = 4.6F + p * (1.8F - 4.6F);
                    cz = 4.8F + p * (3.2F - 4.8F);
                    hot = 1.0F;
                }
                float hw = (out.to[0] - out.from[0]) * 0.5F;
                float hh = out.to[1] - out.from[1];
                float hd = (out.to[2] - out.from[2]) * 0.5F;
                float f0 = Math.max(2.65F, cx - hw);
                float t0 = Math.min(13.35F, cx + hw);
                if (t0 - f0 < 0.08F) {
                    return false;
                }
                out.from[0] = f0;
                out.from[1] = cy;
                out.from[2] = cz - hd;
                out.to[0] = t0;
                out.to[1] = cy + hh;
                out.to[2] = cz + hd;
                if (hot > 0.65F) {
                    setRgb(out, 0xFFF0A8);
                    out.emissive = true;
                } else if (hot > 0.20F) {
                    setRgb(out, 0xF5A623);
                    out.emissive = true;
                }
            }
            case TOKAMAK_ORBIT -> {
                float ox = a.hasOrigin() ? a.ox() : 0.0F;
                float oy = a.hasOrigin() ? a.oy() : 0.0F;
                float oz = a.hasOrigin() ? a.oz() : 0.0F;
                float majorR = a.p0() != 0.0F ? a.p0() : 10.6F;
                float minorR = a.p1() != 0.0F ? a.p1() : 2.5F;
                float q = a.p2() != 0.0F ? a.p2() : 3.0F;
                float spd = a.speed() != 0.0F ? a.speed() : 2.6F;
                float theta = tSec * spd + a.phase();
                float phi = theta * q + a.p3();
                float rad = majorR + minorR * Mth.cos(phi);
                float cx = ox + rad * Mth.cos(theta);
                float cy = oy + minorR * Mth.sin(phi);
                float cz = oz + rad * Mth.sin(theta);
                float hw = (out.to[0] - out.from[0]) * 0.5F;
                float hh = (out.to[1] - out.from[1]) * 0.5F;
                float hd = (out.to[2] - out.from[2]) * 0.5F;
                out.from[0] = cx - hw;
                out.from[1] = cy - hh;
                out.from[2] = cz - hd;
                out.to[0] = cx + hw;
                out.to[1] = cy + hh;
                out.to[2] = cz + hd;
                out.hasRot = true;
                out.rotAxis = 1;
                out.rotAngle = (float) (-theta * 180.0 / Math.PI);
                out.rotOrigin[0] = cx;
                out.rotOrigin[1] = cy;
                out.rotOrigin[2] = cz;
            }
            case ARC_PULLER -> {
                float rate = a.rate() != 0.0F ? a.rate() : 0.20F;
                float u = frac(tSec * rate);
                float dx = 0.0F, dz;
                if (u >= 0.20F && u < 0.38F) {
                    float p = (u - 0.20F) / 0.18F;
                    dz = -3.4F + p * 3.4F;
                } else if (u >= 0.38F && u < 0.64F) {
                    dz = 0.0F;
                } else if (u >= 0.64F && u < 0.80F) {
                    float p = (u - 0.64F) / 0.16F;
                    dx = p * -3.0F;
                    dz = p * -2.0F;
                } else {
                    float p = u >= 0.80F ? (u - 0.80F) / 0.20F : 1.0F;
                    dx = (1.0F - p) * -3.0F;
                    dz = -2.0F - p * 1.4F;
                }
                if (!"rail".equals(a.strA())) {
                    out.from[0] += dx;
                    out.to[0] += dx;
                }
                out.from[2] += dz;
                out.to[2] += dz;
            }
            case SMOOTH_CARGO_TRANSFER -> {
                float spd = a.speed() != 0.0F ? a.speed() : 0.20F;
                float u = frac(tSec * spd + a.phase());
                float half = (out.to[0] - out.from[0]) * 0.5F;
                float lift = a.lift() != 0.0F ? a.lift() : 4.2F;
                float start = a.p0(), end = a.p1();
                float pos, dy = 0.0F;
                if ("loader".equals(a.strA())) {
                    if (u < 0.22F) {
                        pos = start;
                        dy = -(1.0F - smoothstep(u / 0.22F)) * lift;
                    } else if (u < 0.82F) {
                        pos = start + smoothstep((u - 0.22F) / 0.60F) * (end - start);
                    } else {
                        pos = end;
                        dy = -smoothstep((u - 0.82F) / 0.18F) * lift;
                    }
                } else {
                    if (u < 0.18F) {
                        pos = start;
                        dy = -(1.0F - smoothstep(u / 0.18F)) * lift;
                    } else if (u < 0.78F) {
                        pos = start + smoothstep((u - 0.18F) / 0.60F) * (end - start);
                    } else {
                        pos = end;
                        dy = -smoothstep((u - 0.78F) / 0.22F) * lift;
                    }
                }
                out.from[0] = pos - half;
                out.to[0] = pos + half;
                out.from[1] += dy;
                out.to[1] += dy;
            }
            case CARGO_FLAP -> {
                float spd = a.speed() != 0.0F ? a.speed() : 0.20F;
                float u = frac(tSec * spd + a.phase());
                float trg = a.trigger();
                float d1 = Math.min(Math.abs(u - trg), 1.0F - Math.abs(u - trg));
                float trg2 = frac(trg + 0.5F);
                float d2 = Math.min(Math.abs(u - trg2), 1.0F - Math.abs(u - trg2));
                float d = Math.min(d1, d2);
                float open = d < 0.11F ? Mth.cos((d / 0.11F) * (float) (Math.PI * 0.5)) : 0.0F;
                out.hasRot = true;
                out.rotAxis = 2;
                out.rotAngle = open * (a.angle() != 0.0F ? a.angle() : 42.0F);
                out.rotOrigin[0] = a.ox();
                out.rotOrigin[1] = a.oy();
                out.rotOrigin[2] = a.oz();
            }
            case FUEL_FLOW_H -> {
                float spd = a.speed() != 0.0F ? a.speed() : 0.65F;
                float u = frac(tSec * spd + a.phase());
                float x = a.p0() + u * (a.p1() - a.p0());
                float w = out.to[0] - out.from[0];
                out.from[0] = x;
                out.to[0] = x + w;
            }
            case FLAME -> {
                float f = a.freq() != 0.0F ? a.freq() : 3.2F;
                float amp = a.amp() != 0.0F ? a.amp() : 0.45F;
                float sw = a.sway() != 0.0F ? a.sway() : 0.18F;
                float dh = Mth.sin(t * f + a.phase()) * amp + Mth.cos(t * f * 1.7F + a.phase()) * amp * 0.4F;
                float sway = Mth.sin(t * f * 0.8F + a.phase() * 1.3F) * sw;
                out.to[1] = Math.max(out.from[1] + 0.35F, out.to[1] + dh);
                out.from[0] += sway;
                out.to[0] += sway;
            }
            case ARC_BOLT -> {
                int step = Mth.floor(tSec * 18.0F) + a.idx() * 7;
                float amp = a.amp() != 0.0F ? a.amp() : 0.35F;
                float jx = (float) ((Math.sin(step * 12.9898) * 43758.5453) % 1.0) * amp;
                float jz = (float) ((Math.cos(step * 78.233) * 19341.23) % 1.0) * amp;
                out.from[0] += jx;
                out.to[0] += jx;
                out.from[2] += jz;
                out.to[2] += jz;
            }
            case LASER_XY -> {
                float dx = Mth.sin(t * a.p0()) * a.p1();
                float dz = Mth.cos(t * a.p2()) * a.p3();
                if (!"gantry".equals(a.strA())) {
                    out.from[0] += dx;
                    out.to[0] += dx;
                }
                out.from[2] += dz;
                out.to[2] += dz;
            }
            case SCAN_SWEEP -> {
                int ax = a.axis();
                float fq = a.freq() != 0.0F ? a.freq() : 0.85F;
                float amp = a.amp() != 0.0F ? a.amp() : 1.8F;
                float d = Mth.sin(t * fq + a.phase()) * amp;
                out.from[ax] += d;
                out.to[ax] += d;
            }
            case BUBBLE_RISE, FUEL_FLOW -> {
                float spd = a.speed() != 0.0F ? a.speed() : 0.45F;
                float u = frac(tSec * spd + a.phase());
                float y = a.p0() + u * (a.p1() - a.p0());
                float h = out.to[1] - out.from[1];
                out.from[1] = y;
                out.to[1] = y + h;
                if (a.type() == GCMachineAnimRegistry.AnimType.BUBBLE_RISE) {
                    float wob = Mth.sin(u * (float) (Math.PI * 4.0) + a.phase() * 6.0F) * 0.16F;
                    out.from[0] += wob;
                    out.to[0] += wob;
                }
            }
            case AIR_STREAM -> {
                float spd = a.speed() != 0.0F ? a.speed() : 0.65F;
                float u = frac(tSec * spd + a.phase());
                float dist = (a.dist() != 0.0F ? a.dist() : 2.2F) * u;
                float ox = a.dirX() * dist;
                float oy = a.dirY() * dist;
                float oz = a.dirZ() * dist;
                out.from[0] += ox;
                out.to[0] += ox;
                out.from[1] += oy;
                out.to[1] += oy;
                out.from[2] += oz;
                out.to[2] += oz;
                if (out.hasRot) {
                    out.rotOrigin[0] += ox;
                    out.rotOrigin[1] += oy;
                    out.rotOrigin[2] += oz;
                }
                float fade = Mth.sin(u * (float) Math.PI);
                out.alpha = Math.max(0.08F, (el.alpha() < 0.99F ? el.alpha() : 0.70F) * fade);
            }
            case BOB -> {
                float fq = a.freq() != 0.0F ? a.freq() : 1.1F;
                float amp = a.amp() != 0.0F ? a.amp() : 0.45F;
                float dy = Mth.sin(t * fq + a.phase()) * amp;
                out.from[1] += dy;
                out.to[1] += dy;
                if (a.spinY() != 0.0F) {
                    float baseAng = out.hasRot ? out.rotAngle : 0.0F;
                    out.hasRot = true;
                    out.rotAxis = 1;
                    out.rotAngle = baseAng + tSec * a.spinY();
                    out.rotOrigin[0] = a.hasOrigin() ? a.ox() : (out.from[0] + out.to[0]) * 0.5F;
                    out.rotOrigin[1] = a.hasOrigin() ? (a.oy() + dy) : (out.from[1] + out.to[1]) * 0.5F;
                    out.rotOrigin[2] = a.hasOrigin() ? a.oz() : (out.from[2] + out.to[2]) * 0.5F;
                }
            }
            case PULSE_EMISSIVE -> {
                float fq = a.freq() != 0.0F ? a.freq() : 2.0F;
                out.bright = 0.68F + 0.32F * (0.5F + 0.5F * Mth.sin(t * fq + a.phase()));
            }
            case STROBE -> {
                float fq = a.freq() != 0.0F ? a.freq() : 2.8F;
                if (Mth.sin(t * fq + a.phase()) <= 0.0F) {
                    out.emissive = false;
                    setRgb(out, a.colorRgb() >= 0 ? a.colorRgb() : 0x4A2622);
                }
            }
            case OLED_BAR -> {
                float h0 = out.to[1] - out.from[1];
                float minF = a.minFrac();
                float mult = minF + (1.0F - minF) * (0.5F + 0.5F * Mth.sin(t * 1.8F + a.idx() * 1.65F));
                out.to[1] = out.from[1] + Math.max(0.14F, h0 * mult);
            }
            case NONE -> {
            }
        }
        return true;
    }

    private static void setRgb(EvalScratch out, int rgb) {
        out.r = ((rgb >> 16) & 0xFF) / 255.0F;
        out.g = ((rgb >> 8) & 0xFF) / 255.0F;
        out.b = (rgb & 0xFF) / 255.0F;
    }

    private static void emitEvaluatedBox(PoseStack.Pose pose, VertexConsumer vc, EvalScratch s, int light) {
        float x0 = s.from[0], y0 = s.from[1], z0 = s.from[2];
        float x1 = s.to[0], y1 = s.to[1], z1 = s.to[2];
        if (x1 - x0 < 0.001F || y1 - y0 < 0.001F || z1 - z0 < 0.001F) {
            return;
        }

        if (s.hasRot && s.rotAngle != 0.0F) {
            float rad = s.rotAngle * Mth.DEG_TO_RAD;
            s.rotCos = Mth.cos(rad);
            s.rotSin = Mth.sin(rad);
        } else {
            s.rotCos = 1.0F;
            s.rotSin = 0.0F;
        }

        // 8 corners in block space [0..1]
        setCorner(s, 0, x0, y0, z0);
        setCorner(s, 1, x1, y0, z0);
        setCorner(s, 2, x0, y1, z0);
        setCorner(s, 3, x1, y1, z0);
        setCorner(s, 4, x0, y0, z1);
        setCorner(s, 5, x1, y0, z1);
        setCorner(s, 6, x0, y1, z1);
        setCorner(s, 7, x1, y1, z1);

        float boost = (s.emissive ? 1.16F : 1.0F) * s.bright;
        int cr = Mth.clamp(Math.round(s.r * boost * 255.0F), 0, 255);
        int cg = Mth.clamp(Math.round(s.g * boost * 255.0F), 0, 255);
        int cb = Mth.clamp(Math.round(s.b * boost * 255.0F), 0, 255);
        int ca = Mth.clamp(Math.round(s.alpha * 255.0F), 0, 255);

        float u0 = s.tileX * STEP_U + 0.002F;
        float v0 = s.tileY * STEP_V + 0.004F;
        float u1 = u0 + STEP_U - 0.004F;
        float v1 = v0 + STEP_V - 0.008F;

        Matrix4f mat = pose.pose();

        // North (-Z): corners 0, 2, 3, 1
        emitQuad(mat, pose, vc, s, 0, 2, 3, 1, 0, 0, -1, u0, v1, u0, v0, u1, v0, u1, v1, cr, cg, cb, ca, light);
        // South (+Z): corners 4, 5, 7, 6
        emitQuad(mat, pose, vc, s, 4, 5, 7, 6, 0, 0, 1, u0, v1, u1, v1, u1, v0, u0, v0, cr, cg, cb, ca, light);
        // West (-X): corners 0, 4, 6, 2
        emitQuad(mat, pose, vc, s, 0, 4, 6, 2, -1, 0, 0, u0, v1, u1, v1, u1, v0, u0, v0, cr, cg, cb, ca, light);
        // East (+X): corners 1, 3, 7, 5
        emitQuad(mat, pose, vc, s, 1, 3, 7, 5, 1, 0, 0, u0, v1, u0, v0, u1, v0, u1, v1, cr, cg, cb, ca, light);
        // Up (+Y): corners 2, 6, 7, 3
        emitQuad(mat, pose, vc, s, 2, 6, 7, 3, 0, 1, 0, u0, v0, u0, v1, u1, v1, u1, v0, cr, cg, cb, ca, light);
        // Down (-Y): corners 0, 1, 5, 4
        emitQuad(mat, pose, vc, s, 0, 1, 5, 4, 0, -1, 0, u0, v0, u1, v0, u1, v1, u0, v1, cr, cg, cb, ca, light);
    }

    private static void setCorner(EvalScratch s, int idx, float px, float py, float pz) {
        if (s.hasRot && s.rotAngle != 0.0F) {
            float cos = s.rotCos;
            float sin = s.rotSin;
            float ox = s.rotOrigin[0];
            float oy = s.rotOrigin[1];
            float oz = s.rotOrigin[2];
            float x = px - ox;
            float y = py - oy;
            float z = pz - oz;
            if (s.rotAxis == 0) {
                px = x + ox;
                py = y * cos - z * sin + oy;
                pz = y * sin + z * cos + oz;
            } else if (s.rotAxis == 1) {
                px = x * cos + z * sin + ox;
                py = y + oy;
                pz = -x * sin + z * cos + oz;
            } else {
                px = x * cos - y * sin + ox;
                py = x * sin + y * cos + oy;
                pz = z + oz;
            }
        }
        s.cx[idx] = px * INV_16;
        s.cy[idx] = py * INV_16;
        s.cz[idx] = pz * INV_16;
    }

    private static void emitQuad(
            Matrix4f mat,
            PoseStack.Pose pose,
            VertexConsumer vc,
            EvalScratch s,
            int i0, int i1, int i2, int i3,
            float nx, float ny, float nz,
            float u0, float v0,
            float u1, float v1,
            float u2, float v2,
            float u3, float v3,
            int r, int g, int b, int a,
            int light
    ) {
        float tnx;
        float tny;
        float tnz;
        if (s.emissive) {
            // Upward world normal avoids entity side/bottom directional diffuse darkening on full-bright emissives
            tnx = 0.0F;
            tny = 1.0F;
            tnz = 0.0F;
        } else {
            if (s.hasRot && s.rotAngle != 0.0F) {
                float cos = s.rotCos;
                float sin = s.rotSin;
                float rx = nx, ry = ny, rz = nz;
                if (s.rotAxis == 0) {
                    ny = ry * cos - rz * sin;
                    nz = ry * sin + rz * cos;
                } else if (s.rotAxis == 1) {
                    nx = rx * cos + rz * sin;
                    nz = -rx * sin + rz * cos;
                } else {
                    nx = rx * cos - ry * sin;
                    ny = rx * sin + ry * cos;
                }
            }
            pose.transformNormal(nx, ny, nz, s.norm);
            tnx = s.norm.x;
            tny = s.norm.y;
            tnz = s.norm.z;
        }

        emitVertex(mat, vc, s, i0, u0, v0, r, g, b, a, light, tnx, tny, tnz);
        emitVertex(mat, vc, s, i1, u1, v1, r, g, b, a, light, tnx, tny, tnz);
        emitVertex(mat, vc, s, i2, u2, v2, r, g, b, a, light, tnx, tny, tnz);
        emitVertex(mat, vc, s, i3, u3, v3, r, g, b, a, light, tnx, tny, tnz);
    }

    private static void emitVertex(
            Matrix4f mat,
            VertexConsumer vc,
            EvalScratch s,
            int cornerIdx,
            float u, float v,
            int r, int g, int b, int a,
            int light,
            float nx, float ny, float nz
    ) {
        mat.transformPosition(s.cx[cornerIdx], s.cy[cornerIdx], s.cz[cornerIdx], s.pos);
        vc.addVertex(s.pos.x, s.pos.y, s.pos.z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(nx, ny, nz);
    }

    private static final class EvalScratch {
        final float[] from = new float[3];
        final float[] to = new float[3];
        final float[] rotOrigin = new float[3];
        final float[] cx = new float[8];
        final float[] cy = new float[8];
        final float[] cz = new float[8];
        final Vector3f pos = new Vector3f();
        final Vector3f norm = new Vector3f();
        float r, g, b, alpha, bright;
        boolean emissive;
        int tileX, tileY;
        boolean hasRot;
        int rotAxis;
        float rotAngle;
        float rotCos;
        float rotSin;
    }
}
