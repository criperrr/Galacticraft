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
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/**
 * Shared zero-alloc rendering helpers for {@code 3x2x2} industrial multiblock BERs:
 * facing yaw transform, 4-stage mechanical assembly animation, and shaded box primitive.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialMultiblockRenderHelper {
    public static final ResourceLocation TEX_TITANIUM = Constant.id("textures/block/machine_v5/dark_titanium_chassis.png");
    public static final ResourceLocation TEX_STEEL = Constant.id("textures/block/machine_v5/industrial_steel.png");
    public static final ResourceLocation TEX_CONCRETE = Constant.id("textures/block/machine_v5/industrial_concrete.png");
    public static final ResourceLocation TEX_IRON = Constant.id("textures/block/machine_v5/dark_iron.png");
    public static final ResourceLocation TEX_COPPER = Constant.id("textures/block/machine_v5/machined_copper.png");
    public static final ResourceLocation TEX_GLASS = Constant.id("textures/block/machine_v5/reinforced_chamber_glass.png");
    public static final ResourceLocation TEX_ACID_GLASS = Constant.id("textures/block/machine_v5/acid_glass.png");
    public static final ResourceLocation TEX_CRYO_GLASS = Constant.id("textures/block/machine_v5/cryo_condenser_glass.png");
    public static final ResourceLocation TEX_AMBER = Constant.id("textures/block/machine_v5/safety_amber.png");
    public static final ResourceLocation TEX_MOLTEN = Constant.id("textures/block/machine_v5/molten_metal_emissive.png");
    public static final ResourceLocation TEX_COIL = Constant.id("textures/block/machine_v5/induction_coil_emissive.png");
    public static final ResourceLocation TEX_KILN = Constant.id("textures/block/machine_v5/kiln_drum.png");
    public static final ResourceLocation TEX_ROLLER = Constant.id("textures/block/machine_v5/roller_steel.png");

    // Real animated Minecraft/GC fluid sprites on InventoryMenu.BLOCK_ATLAS (rendered opaque via entitySolid so liquids
    // stay 100% vivid and identifiable behind borosilicate glass in Vanilla, Sodium, and Iris!)
    public static final ResourceLocation SPRITE_CRUDE_OIL = Constant.id("block/fluid/crude_oil_still");
    public static final ResourceLocation SPRITE_RP1_FUEL = Constant.id("block/fluid/fuel_still");
    public static final ResourceLocation SPRITE_WATER = ResourceLocation.withDefaultNamespace("block/water_still");
    public static final ResourceLocation SPRITE_HYDROGEN = Constant.id("block/fluid/liquid_hydrogen_still");
    public static final ResourceLocation SPRITE_OXYGEN = Constant.id("block/fluid/liquid_oxygen_still");
    public static final ResourceLocation SPRITE_METHANE = Constant.id("block/fluid/liquid_methane_still");
    public static final ResourceLocation SPRITE_NITROGEN = Constant.id("block/fluid/liquid_nitrogen_still");
    public static final ResourceLocation SPRITE_HELIUM = Constant.id("block/fluid/liquid_helium_still");
    public static final ResourceLocation SPRITE_ARGON = Constant.id("block/fluid/liquid_argon_still");
    public static final ResourceLocation SPRITE_KRYPTON = Constant.id("block/fluid/liquid_krypton_still");
    public static final ResourceLocation SPRITE_XENON = Constant.id("block/fluid/liquid_xenon_still");
    public static final ResourceLocation SPRITE_N2O4 = Constant.id("block/fluid/liquid_n2o4_still");
    public static final ResourceLocation SPRITE_MONOPROPELLANT = Constant.id("block/fluid/monopropellant_still");
    public static final ResourceLocation SPRITE_SULFURIC_ACID = Constant.id("block/fluid/sulfuric_acid_still");

    public record FluidVisual(@NotNull ResourceLocation sprite, float r, float g, float b) {
    }

    private static final FluidVisual VIS_WATER = new FluidVisual(SPRITE_WATER, 0.24F, 0.62F, 1.00F);
    private static final FluidVisual VIS_OXYGEN = new FluidVisual(SPRITE_OXYGEN, 0.42F, 0.86F, 1.00F);
    private static final FluidVisual VIS_HYDROGEN = new FluidVisual(SPRITE_HYDROGEN, 0.86F, 0.96F, 1.00F);
    private static final FluidVisual VIS_METHANE = new FluidVisual(SPRITE_METHANE, 0.96F, 0.72F, 0.28F);
    private static final FluidVisual VIS_NITROGEN = new FluidVisual(SPRITE_NITROGEN, 0.56F, 0.74F, 0.98F);
    private static final FluidVisual VIS_HELIUM = new FluidVisual(SPRITE_HELIUM, 0.98F, 0.86F, 0.52F);
    private static final FluidVisual VIS_ARGON = new FluidVisual(SPRITE_ARGON, 0.76F, 0.56F, 0.98F);
    private static final FluidVisual VIS_KRYPTON = new FluidVisual(SPRITE_KRYPTON, 0.62F, 0.92F, 0.76F);
    private static final FluidVisual VIS_XENON = new FluidVisual(SPRITE_XENON, 0.44F, 0.68F, 1.00F);
    private static final FluidVisual VIS_N2O4 = new FluidVisual(SPRITE_N2O4, 0.92F, 0.36F, 0.16F);
    private static final FluidVisual VIS_MONOPROP = new FluidVisual(SPRITE_MONOPROPELLANT, 0.98F, 0.78F, 0.24F);
    private static final FluidVisual VIS_SULFURIC = new FluidVisual(SPRITE_SULFURIC_ACID, 0.78F, 0.96F, 0.24F);
    private static final FluidVisual VIS_CO2 = new FluidVisual(SPRITE_NITROGEN, 0.78F, 0.82F, 0.86F);
    private static final FluidVisual VIS_FUEL = new FluidVisual(SPRITE_RP1_FUEL, 0.96F, 0.68F, 0.18F);
    private static final FluidVisual VIS_OIL = new FluidVisual(SPRITE_CRUDE_OIL, 0.22F, 0.20F, 0.22F);

    /**
     * Zero-alloc resolver mapping a synced fluid registry path (e.g. {@code "liquid_oxygen"}, {@code "methane"},
     * {@code "water"}) to its vivid opaque {@link FluidVisual} sprite and tint.
     */
    public static @NotNull FluidVisual resolveFluidVisual(@NotNull String fluidPath) {
        if (fluidPath.isEmpty()) {
            return VIS_OXYGEN;
        }
        if (fluidPath.contains("water")) return VIS_WATER;
        if (fluidPath.contains("hydrogen") || fluidPath.contains("deuterium")) return VIS_HYDROGEN;
        if (fluidPath.contains("oxygen")) return VIS_OXYGEN;
        if (fluidPath.contains("methane")) return VIS_METHANE;
        if (fluidPath.contains("carbon_dioxide") || fluidPath.contains("co2")) return VIS_CO2;
        if (fluidPath.contains("n2o4") || fluidPath.contains("nitrogen_dioxide") || fluidPath.contains("tetroxide")) return VIS_N2O4;
        if (fluidPath.contains("nitrogen")) return VIS_NITROGEN;
        if (fluidPath.contains("helium")) return VIS_HELIUM;
        if (fluidPath.contains("argon")) return VIS_ARGON;
        if (fluidPath.contains("krypton")) return VIS_KRYPTON;
        if (fluidPath.contains("xenon")) return VIS_XENON;
        if (fluidPath.contains("monoprop") || fluidPath.contains("hydrazine")) return VIS_MONOPROP;
        if (fluidPath.contains("sulfuric")) return VIS_SULFURIC;
        if (fluidPath.contains("oil")) return VIS_OIL;
        if (fluidPath.contains("fuel")) return VIS_FUEL;
        return VIS_OXYGEN;
    }

    /**
     * Returns {@code true} when {@code fluidPath} represents a gaseous fluid (accumulates top-down in
     * sight-glass columns), and {@code false} for liquids (pool bottom-up).
     */
    public static boolean isGasFluidPath(@NotNull String fluidPath) {
        if (fluidPath.isEmpty()) {
            return false;
        }
        if (fluidPath.startsWith("liquid_")
                || (fluidPath.contains("water") && !fluidPath.contains("vapor"))
                || fluidPath.contains("oil")
                || fluidPath.contains("fuel")
                || fluidPath.contains("acid")
                || fluidPath.contains("monoprop")
                || fluidPath.contains("lava")) {
            return false;
        }
        return true;
    }

    private IndustrialMultiblockRenderHelper() {
    }

    public static void applyFacingTransform(@NotNull PoseStack poseStack, @NotNull Direction facing) {
        poseStack.translate(0.5F, 0.0F, 0.5F);
        float yaw = switch (facing) {
            case SOUTH -> 180.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
    }

    public static float smoothStep(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /**
     * Renders the universal 4-stage mechanical assembly sequence for a {@code 3x2x2} industrial multiblock.
     */
    public static void renderFourStageAssembly(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            float progress,
            int packedLight,
            @NotNull ResourceLocation coreAccentTex
    ) {
        renderFourStageAssembly(poseStack, buffer, progress, packedLight, coreAccentTex,
                -1.0F, 0.0F, 0.0F, 2.0F, 2.0F, 2.0F);
    }

    /**
     * Renders the universal 4-stage mechanical assembly sequence scaled cleanly to any formed multiblock
     * footprint {@code [minX..maxX] x [minY..maxY] x [minZ..maxZ]} in canonical master-relative blocks.
     */
    public static void renderFourStageAssembly(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            float progress,
            int packedLight,
            @NotNull ResourceLocation coreAccentTex,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ
    ) {
        float s1 = smoothStep(0.00F, 0.25F, progress);
        float s2 = smoothStep(0.25F, 0.50F, progress);
        float s3 = smoothStep(0.50F, 0.80F, progress);
        float s4 = smoothStep(0.80F, 1.00F, progress);

        float spanX = Math.max(1.0F, maxX - minX);
        float spanY = Math.max(1.0F, maxY - minY);
        float spanZ = Math.max(1.0F, maxZ - minZ);
        float midX = (minX + maxX) * 0.5F;

        if (s1 > 0.01F) {
            float lift = (1.0F - s1) * 0.16F;
            drawBox(poseStack, buffer.getBuffer(RenderType.entitySolid(TEX_CONCRETE)),
                    minX + 0.04F, minY + lift, minZ + 0.04F,
                    maxX - 0.04F, minY + 0.22F + lift, maxZ - 0.04F,
                    packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (s2 > 0.01F) {
            float slide = (1.0F - s2) * 0.45F;
            float sideW = Math.min(0.70F, spanX * 0.26F);
            float housingTop = minY + Math.min(spanY * 0.72F, spanY - 0.30F);
            VertexConsumer ti = buffer.getBuffer(RenderType.entitySolid(TEX_TITANIUM));
            drawBox(poseStack, ti,
                    minX + 0.06F - slide, minY + 0.22F, minZ + 0.12F,
                    minX + 0.06F + sideW - slide, housingTop, maxZ - 0.12F,
                    packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
            drawBox(poseStack, ti,
                    maxX - 0.06F - sideW + slide, minY + 0.22F, minZ + 0.12F,
                    maxX - 0.06F + slide, housingTop, maxZ - 0.12F,
                    packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (s3 > 0.01F) {
            float drop = (1.0F - s3) * 0.70F;
            float coreHalfW = Math.min(0.60F, spanX * 0.28F);
            drawBox(poseStack, buffer.getBuffer(RenderType.entitySolid(coreAccentTex)),
                    midX - coreHalfW, minY + 0.28F + drop, minZ + 0.18F,
                    midX + coreHalfW, maxY - 0.18F + drop, maxZ - 0.18F,
                    packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (s4 > 0.05F) {
            VertexConsumer led = buffer.getBuffer(RenderType.entityTranslucentEmissive(TEX_AMBER));
            drawBox(poseStack, led,
                    midX - 0.12F, maxY - 0.14F, minZ + 0.20F,
                    midX + 0.12F, maxY - 0.02F, minZ + 0.44F,
                    LightTexture.FULL_BRIGHT, 1.0F, 0.90F, 0.40F, s4);
        }
    }

    public static void drawBox(
            @NotNull PoseStack poseStack,
            @NotNull VertexConsumer vc,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int light,
            float r, float g, float b, float a
    ) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        // North (-Z)
        quad(vc, m, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, light, r * 0.92F, g * 0.92F, b * 0.92F, a);
        // South (+Z)
        quad(vc, m, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, light, r * 0.88F, g * 0.88F, b * 0.88F, a);
        // West (-X)
        quad(vc, m, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, light, r * 0.84F, g * 0.84F, b * 0.84F, a);
        // East (+X)
        quad(vc, m, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, light, r * 0.84F, g * 0.84F, b * 0.84F, a);
        // Up (+Y)
        quad(vc, m, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, light, r, g, b, a);
        // Down (-Y)
        quad(vc, m, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, light, r * 0.72F, g * 0.72F, b * 0.72F, a);
    }

    /**
     * Draws an opaque, vividly identifiable animated fluid volume using a real {@code BLOCK_ATLAS}
     * fluid sprite in {@link RenderType#entitySolid(ResourceLocation)}, preventing translucent
     * wash-out or depth-sorting invisibility behind borosilicate sight-glass under Sodium/Iris.
     */
    public static void drawFluidBox(
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            @NotNull ResourceLocation spriteId,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int light,
            float r, float g, float b
    ) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(spriteId);
        VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        quadUv(vc, m, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, light, r * 0.94F, g * 0.94F, b * 0.94F, 1.0F, u0, v0, u1, v1);
        quadUv(vc, m, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, light, r * 0.90F, g * 0.90F, b * 0.90F, 1.0F, u0, v0, u1, v1);
        quadUv(vc, m, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, light, r * 0.86F, g * 0.86F, b * 0.86F, 1.0F, u0, v0, u1, v1);
        quadUv(vc, m, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, light, r * 0.86F, g * 0.86F, b * 0.86F, 1.0F, u0, v0, u1, v1);
        quadUv(vc, m, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, light, r, g, b, 1.0F, u0, v0, u1, v1);
        quadUv(vc, m, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, light, r * 0.74F, g * 0.74F, b * 0.74F, 1.0F, u0, v0, u1, v1);
    }

    private static void quad(
            VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int light, float r, float g, float b, float a
    ) {
        quadUv(vc, m, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, light, r, g, b, a, 0.0F, 0.0F, 1.0F, 1.0F);
    }

    private static void quadUv(
            VertexConsumer vc, Matrix4f m, PoseStack.Pose pose,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int light, float r, float g, float b, float a,
            float u0, float v0, float u1, float v1
    ) {
        vc.addVertex(m, x0, y0, z0).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
