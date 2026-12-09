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

package dev.galacticraft.mod.client.render.entity.model;

import dev.galacticraft.api.suit.SpaceSuitTier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Multi-part sculpted 3D space suit geometry baked per {@link SpaceSuitTier} and arm slimness
 * (Steve 4px vs Alex 3px for IVA) over an isolated 256x256 16-tile (64x64 each) aerospace material atlas.
 * <p>
 * Every material tile is 64x64 px so no box UV footprint can bleed across adjacent material regions.
 */
@Environment(EnvType.CLIENT)
public final class SpaceSuitArmorModel {
    // 256x256 16-tile (64x64 each) isolated aerospace material UV origins
    private static final int U_PRIMARY = 0;
    private static final int V_PRIMARY = 0;
    private static final int U_SECONDARY = 64;
    private static final int V_SECONDARY = 0;
    private static final int U_DARK = 128;
    private static final int V_DARK = 0;
    private static final int U_METAL = 192;
    private static final int V_METAL = 0;

    private static final int U_ACCENT = 0;
    private static final int V_ACCENT = 64;
    private static final int U_BELLOWS = 64;
    private static final int V_BELLOWS = 64;
    private static final int U_HAZARD = 128;
    private static final int V_HAZARD = 64;
    private static final int U_LOUVRES = 192;
    private static final int V_LOUVRES = 64;

    private static final int U_RED_VALVE = 0;
    private static final int V_RED_VALVE = 128;
    private static final int U_GAUGE = 64;
    private static final int V_GAUGE = 128;
    private static final int U_PATCH = 128;
    private static final int V_PATCH = 128;
    private static final int U_CARBON = 192;
    private static final int V_CARBON = 128;

    private static final int U_EMISSIVE = 0;
    private static final int V_EMISSIVE = 192;
    private static final int U_GOLD_FOIL = 64;
    private static final int V_GOLD_FOIL = 192;
    private static final int U_WHITE = 128;
    private static final int V_WHITE = 192;
    private static final int U_TREAD = 192;
    private static final int V_TREAD = 192;

    public final SpaceSuitTier tier;
    public final boolean slimArms;

    public final ModelPart headShell;
    public final ModelPart visorRoot;
    public final ModelPart visorGlass;
    public final @Nullable ModelPart sunShield;
    public final @Nullable ModelPart hazardBeacon;

    public final ModelPart bodyShell;
    public final @Nullable ModelPart wingUpperLeft;
    public final @Nullable ModelPart wingUpperRight;
    public final @Nullable ModelPart wingLowerLeft;
    public final @Nullable ModelPart wingLowerRight;
    public final @Nullable ModelPart rcsPod;

    public final ModelPart rightArm;
    public final ModelPart leftArm;
    public final ModelPart rightLeg;
    public final ModelPart leftLeg;
    public final ModelPart rightBoot;
    public final ModelPart leftBoot;

    public final float chestMonitorZ;
    public final float chestMonitorY;
    public final float chestMonitorW;
    public final float chestMonitorH;

    public SpaceSuitArmorModel(@NotNull SpaceSuitTier tier, boolean slimArms) {
        this.tier = tier;
        this.slimArms = slimArms;

        ModelPart root = createLayerDefinition(tier, slimArms).bakeRoot();
        this.headShell = root.getChild("head_shell");
        this.visorRoot = root.getChild("visor_root");
        this.visorGlass = this.visorRoot.getChild("visor_glass");
        this.sunShield = this.visorRoot.hasChild("sun_shield") ? this.visorRoot.getChild("sun_shield") : null;
        this.hazardBeacon = this.headShell.hasChild("hazard_beacon") ? this.headShell.getChild("hazard_beacon") : null;

        this.bodyShell = root.getChild("body_shell");
        this.wingUpperLeft = this.bodyShell.hasChild("wing_ul") ? this.bodyShell.getChild("wing_ul") : null;
        this.wingUpperRight = this.bodyShell.hasChild("wing_ur") ? this.bodyShell.getChild("wing_ur") : null;
        this.wingLowerLeft = this.bodyShell.hasChild("wing_ll") ? this.bodyShell.getChild("wing_ll") : null;
        this.wingLowerRight = this.bodyShell.hasChild("wing_lr") ? this.bodyShell.getChild("wing_lr") : null;
        this.rcsPod = this.bodyShell.hasChild("rcs_pod") ? this.bodyShell.getChild("rcs_pod") : null;

        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.rightBoot = root.getChild("right_boot");
        this.leftBoot = root.getChild("left_boot");

        if (tier.isIva()) {
            this.chestMonitorZ = -2.86F;
            this.chestMonitorY = 3.15F;
            this.chestMonitorW = 2.85F;
            this.chestMonitorH = 1.70F;
        } else if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            this.chestMonitorZ = -4.85F;
            this.chestMonitorY = 2.95F;
            this.chestMonitorW = 3.70F;
            this.chestMonitorH = 2.15F;
        } else {
            this.chestMonitorZ = -4.46F;
            this.chestMonitorY = 2.95F;
            this.chestMonitorW = 3.50F;
            this.chestMonitorH = 2.05F;
        }
    }

    public void copyHeadFrom(@NotNull HumanoidModel<?> parent) {
        this.headShell.copyFrom(parent.head);
        this.visorRoot.copyFrom(parent.head);
    }

    public void copyChestFrom(@NotNull HumanoidModel<?> parent) {
        this.bodyShell.copyFrom(parent.body);
        this.rightArm.copyFrom(parent.rightArm);
        this.leftArm.copyFrom(parent.leftArm);
    }

    public void copyLegsFrom(@NotNull HumanoidModel<?> parent) {
        this.rightLeg.copyFrom(parent.rightLeg);
        this.leftLeg.copyFrom(parent.leftLeg);
    }

    public void copyBootsFrom(@NotNull HumanoidModel<?> parent) {
        this.rightBoot.copyFrom(parent.rightLeg);
        this.leftBoot.copyFrom(parent.leftLeg);
    }

    /**
     * Updates brow-hinged visor rotation and alert-only EVA3 beacon rotation (head slot only).
     */
    public void applyHeadAnimations(float visorOpen01, float animSeconds, float stressLevel) {
        float eased = visorOpen01 * visorOpen01 * (3.0F - 2.0F * visorOpen01);
        this.visorGlass.xRot = -eased * (106.0F * Mth.DEG_TO_RAD);
        if (this.sunShield != null) {
            float shieldStage = Mth.clamp(eased * 1.35F, 0.0F, 1.0F);
            this.sunShield.xRot = -shieldStage * (114.0F * Mth.DEG_TO_RAD);
        }
        if (this.hazardBeacon != null) {
            this.hazardBeacon.yRot = stressLevel >= 0.25F ? (animSeconds * (stressLevel >= 0.65F ? 7.5F : 3.2F)) : 0.0F;
        }
    }

    /**
     * Updates rigid EVA4 thermal radiator wing deploy angle (chest slot only; ZERO idle flapping).
     */
    public void applyChestAnimations(float wingDeploy01) {
        if (this.wingUpperLeft != null && this.wingUpperRight != null
                && this.wingLowerLeft != null && this.wingLowerRight != null) {
            float wingEase = wingDeploy01 * wingDeploy01 * (3.0F - 2.0F * wingDeploy01);
            float upperAngle = Mth.lerp(wingEase, 0.08F, 0.78F);
            float lowerAngle = Mth.lerp(wingEase, 0.08F, 0.62F);
            this.wingUpperLeft.zRot = -upperAngle;
            this.wingUpperRight.zRot = upperAngle;
            this.wingLowerLeft.zRot = -lowerAngle;
            this.wingLowerRight.zRot = lowerAngle;
        }
    }

    private static LayerDefinition createLayerDefinition(SpaceSuitTier tier, boolean slimArms) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        boolean iva = tier.isIva();

        buildHelmet(root, tier, iva);
        buildTorsoAndPlss(root, tier, iva);
        buildArms(root, tier, iva, slimArms);
        buildLegsAndBoots(root, tier, iva);

        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void buildHelmet(PartDefinition root, SpaceSuitTier tier, boolean iva) {
        float hw = iva ? (tier == SpaceSuitTier.IVA_FLIGHT ? 5.05F : 5.15F)
                : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 5.90F : 5.60F);
        float wall = iva ? 0.45F : 0.65F;
        float topY = iva ? -9.25F : -9.95F;
        float botY = 0.25F;
        float h = botY - topY;
        float chinH = iva ? 1.55F : 1.75F;
        float browH = iva ? 1.15F : 1.55F;
        float portH = h - chinH - browH;
        float browY = topY + browH;
        float frontDepth = iva ? 0.55F : 0.85F;

        CubeListBuilder head = CubeListBuilder.create();

        // Machined metal neck disconnect ring strictly BELOW vanilla head y=0 (zero chin clip!)
        head.texOffs(U_METAL, V_METAL).addBox(-hw + 0.35F, 0.05F, -hw + 0.35F, (hw - 0.35F) * 2.0F, 0.75F, (hw - 0.35F) * 2.0F);
        head.texOffs(U_DARK, V_DARK).addBox(-hw + 0.55F, 0.75F, -hw + 0.55F, (hw - 0.55F) * 2.0F, 0.45F, (hw - 0.55F) * 2.0F);

        // Main outer pressure shell (back, left, right, roof)
        head.texOffs(U_PRIMARY, V_PRIMARY).addBox(-hw, topY, hw - wall, hw * 2.0F, h, wall);
        head.texOffs(U_PRIMARY, V_PRIMARY).addBox(-hw, topY, -hw, wall, h, hw * 2.0F);
        head.texOffs(U_PRIMARY, V_PRIMARY).addBox(hw - wall, topY, -hw, wall, h, hw * 2.0F);
        head.texOffs(U_PRIMARY, V_PRIMARY).addBox(-hw, topY - 0.55F, -hw, hw * 2.0F, 0.80F, hw * 2.0F);

        // Stepped beveled crown dome + rear occipital shell (eliminates boxy cube silhouette!)
        head.texOffs(U_SECONDARY, V_SECONDARY).addBox(-hw * 0.76F, topY - 1.15F, -hw * 0.72F, hw * 1.52F, 0.65F, hw * 1.48F);
        head.texOffs(U_DARK, V_DARK).addBox(-hw * 0.42F, topY - 0.4F, hw - 0.1F, hw * 0.84F, h * 0.75F, 0.55F);

        // Stepped front viewport surround: recessed dark gasket + armored chin guard + overhanging brow hood
        head.texOffs(U_PRIMARY, V_PRIMARY).addBox(-hw, botY - chinH, -hw, hw * 2.0F, chinH, frontDepth);
        head.texOffs(U_DARK, V_DARK).addBox(-hw * 0.68F, botY - chinH + 0.35F, -hw - 0.28F, hw * 1.36F, 0.90F, 0.35F);
        head.texOffs(U_DARK, V_DARK).addBox(-hw, topY, -hw - 0.25F, hw * 2.0F, browH, frontDepth + 0.35F);
        head.texOffs(U_DARK, V_DARK).addBox(-hw, browY, -hw - 0.12F, wall + 0.25F, portH, frontDepth + 0.12F);
        head.texOffs(U_DARK, V_DARK).addBox(hw - wall - 0.25F, browY, -hw - 0.12F, wall + 0.25F, portH, frontDepth + 0.12F);

        // Side rotary visor hinge discs (all 6 tiers!)
        head.texOffs(U_METAL, V_METAL).addBox(-hw - 0.45F, browY - 0.55F, -hw + 0.9F, 0.50F, 1.55F, 1.55F);
        head.texOffs(U_METAL, V_METAL).addBox(hw - 0.05F, browY - 0.55F, -hw + 0.9F, 0.50F, 1.55F, 1.55F);

        // Tier-specific 3D helmet hardware matching Three.js showcase 1:1
        if (tier == SpaceSuitTier.IVA_FLIGHT) {
            // SpaceX Dragon sleek black contour brow + rear spine
            head.texOffs(U_DARK, V_DARK).addBox(-1.2F, topY - 1.25F, -hw * 0.65F, 2.4F, 0.25F, hw * 1.45F);
        } else if (tier == SpaceSuitTier.IVA_ATMOSPHERIC) {
            // NASA OCSS bright silver temple latches & reflective crown stripe
            head.texOffs(U_METAL, V_METAL).addBox(-1.4F, topY - 1.25F, -hw * 0.6F, 2.8F, 0.25F, hw * 1.3F);
            head.texOffs(U_SECONDARY, V_SECONDARY).addBox(-hw - 0.25F, browY + 1.5F, -1.0F, 0.35F, 2.2F, 2.6F);
            head.texOffs(U_SECONDARY, V_SECONDARY).addBox(hw - 0.10F, browY + 1.5F, -1.0F, 0.35F, 2.2F, 2.6F);
        } else if (tier == SpaceSuitTier.EVA_ORBITAL) {
            // AxEMU cobalt visor shroud, twin brow headlamps, side comms pods + antenna
            head.texOffs(U_ACCENT, V_ACCENT).addBox(-hw - 0.15F, topY - 0.65F, -hw - 0.55F, hw * 2.0F + 0.3F, 1.05F, 2.4F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-hw + 0.7F, topY - 0.25F, -hw - 0.68F, 2.0F, 0.70F, 0.30F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(hw - 2.7F, topY - 0.25F, -hw - 0.68F, 2.0F, 0.70F, 0.30F);
            head.texOffs(U_DARK, V_DARK).addBox(-hw - 0.85F, browY + 0.4F, -0.8F, 0.90F, 3.2F, 3.2F);
            head.texOffs(U_DARK, V_DARK).addBox(hw - 0.05F, browY + 0.4F, -0.8F, 0.90F, 3.2F, 3.2F);
            head.texOffs(U_METAL, V_METAL).addBox(hw + 0.45F, topY - 3.6F, 0.5F, 0.35F, 4.6F, 0.35F);
        } else if (tier == SpaceSuitTier.EVA_CRYO_THERMAL) {
            // xEMU / Z-2 white thermal crown cap + glowing cyan EL temple lines + twin floodlights
            head.texOffs(U_WHITE, V_WHITE).addBox(-hw * 0.88F, topY - 1.25F, -hw * 0.85F, hw * 1.76F, 0.85F, hw * 1.70F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-hw - 0.22F, browY - 0.6F, -hw + 0.2F, 0.28F, 0.45F, hw * 1.75F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(hw - 0.06F, browY - 0.6F, -hw + 0.2F, 0.28F, 0.45F, hw * 1.75F);
            head.texOffs(U_DARK, V_DARK).addBox(-hw + 0.5F, topY - 0.7F, -hw - 0.7F, 2.2F, 1.15F, 0.85F);
            head.texOffs(U_DARK, V_DARK).addBox(hw - 2.7F, topY - 0.7F, -hw - 0.7F, 2.2F, 1.15F, 0.85F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-hw + 0.8F, topY - 0.45F, -hw - 0.82F, 1.6F, 0.65F, 0.20F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(hw - 2.4F, topY - 0.45F, -hw - 0.82F, 1.6F, 0.65F, 0.20F);
            head.texOffs(U_METAL, V_METAL).addBox(-hw - 0.75F, browY + 0.8F, -0.5F, 0.80F, 2.8F, 2.8F);
            head.texOffs(U_METAL, V_METAL).addBox(hw - 0.05F, browY + 0.8F, -0.5F, 0.80F, 2.8F, 2.8F);
        } else if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            // AX-5 / Exosuit ADS heavy yellow/black welded roll-cage, armored cheek bumpers & top brow visor guard
            head.texOffs(U_HAZARD, V_HAZARD).addBox(-hw - 0.35F, topY - 0.75F, -hw - 0.65F, hw * 2.0F + 0.7F, 1.15F, 1.45F);
            head.texOffs(U_ACCENT, V_ACCENT).addBox(-hw - 0.65F, topY - 1.10F, -hw - 0.35F, 0.70F, 0.85F, hw * 2.0F + 0.7F);
            head.texOffs(U_ACCENT, V_ACCENT).addBox(hw - 0.05F, topY - 1.10F, -hw - 0.35F, 0.70F, 0.85F, hw * 2.0F + 0.7F);
            head.texOffs(U_ACCENT, V_ACCENT).addBox(-hw - 0.65F, topY - 0.30F, hw - 0.35F, 0.70F, h + 0.4F, 0.70F);
            head.texOffs(U_ACCENT, V_ACCENT).addBox(hw - 0.05F, topY - 0.30F, hw - 0.35F, 0.70F, h + 0.4F, 0.70F);
            head.texOffs(U_ACCENT, V_ACCENT).addBox(-hw - 0.65F, topY - 1.10F, hw - 0.35F, hw * 2.0F + 1.3F, 0.75F, 0.70F);
            // Heavy armored cheek/chin cages & ear pressure valves
            head.texOffs(U_SECONDARY, V_SECONDARY).addBox(-hw - 0.95F, browY + 0.6F, -1.2F, 1.00F, 3.6F, 3.6F);
            head.texOffs(U_SECONDARY, V_SECONDARY).addBox(hw - 0.05F, browY + 0.6F, -1.2F, 1.00F, 3.6F, 3.6F);
            head.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(-hw - 1.25F, browY + 1.8F, -0.2F, 0.40F, 1.2F, 1.2F);
        } else {
            // Mk.IV Deep-Space sleek white armored brow hood + dorsal telemetry fin + violet optical sensors
            head.texOffs(U_SECONDARY, V_SECONDARY).addBox(-hw * 0.92F, topY - 0.70F, -hw - 0.55F, hw * 1.84F, 1.20F, 3.0F);
            head.texOffs(U_CARBON, V_CARBON).addBox(-0.65F, topY - 2.35F, -hw * 0.25F, 1.30F, 1.35F, hw * 1.25F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-0.35F, topY - 2.55F, -hw * 0.10F, 0.70F, 0.35F, hw * 1.05F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-hw + 0.85F, topY - 0.30F, -hw - 0.65F, 1.80F, 0.50F, 0.25F);
            head.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(hw - 2.65F, topY - 0.30F, -hw - 0.65F, 1.80F, 0.50F, 0.25F);
            head.texOffs(U_DARK, V_DARK).addBox(-hw - 0.70F, browY + 0.5F, -0.9F, 0.75F, 3.0F, 3.2F);
            head.texOffs(U_DARK, V_DARK).addBox(hw - 0.05F, browY + 0.5F, -0.9F, 0.75F, 3.0F, 3.2F);
        }

        PartDefinition headPart = root.addOrReplaceChild("head_shell", head, PartPose.ZERO);
        if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            headPart.addOrReplaceChild(
                    "hazard_beacon",
                    CubeListBuilder.create()
                            .texOffs(U_METAL, V_METAL).addBox(-1.15F, -0.55F, -1.15F, 2.3F, 0.55F, 2.3F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-0.85F, -1.85F, -0.85F, 1.7F, 1.30F, 1.7F)
                            .texOffs(U_DARK, V_DARK).addBox(-0.95F, -2.10F, -0.95F, 1.9F, 0.30F, 1.9F),
                    PartPose.offset(0.0F, topY - 1.15F, 0.0F)
            );
        }

        // Clean brow-hinged optical visor glass (Pass 2 — ZERO HUD on helmet!)
        PartDefinition visorRoot = root.addOrReplaceChild("visor_root", CubeListBuilder.create(), PartPose.ZERO);
        float portW = (hw - wall - 0.15F) * 2.0F;
        visorRoot.addOrReplaceChild(
                "visor_glass",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-portW * 0.5F, 0.0F, -0.32F, portW, portH + 0.25F, 0.35F),
                PartPose.offset(0.0F, browY, -hw - 0.14F)
        );
        boolean dualVisor = (tier != SpaceSuitTier.IVA_FLIGHT && tier != SpaceSuitTier.EVA_ORBITAL);
        if (dualVisor) {
            visorRoot.addOrReplaceChild(
                    "sun_shield",
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-(portW + 0.5F) * 0.5F, -0.15F, -0.62F, portW + 0.5F, portH * 0.76F, 0.25F),
                    PartPose.offset(0.0F, browY - 0.05F, -hw - 0.18F)
            );
        }
    }

    private static void buildTorsoAndPlss(PartDefinition root, SpaceSuitTier tier, boolean iva) {
        CubeListBuilder body = CubeListBuilder.create();

        if (iva) {
            // Slim skin-aligned torso (0.375px clearance past vanilla jacket layer)
            body.texOffs(U_PRIMARY, V_PRIMARY).addBox(-4.38F, -0.05F, -2.38F, 8.76F, 12.1F, 4.76F);
            // Machined collar & waist belt + buckle
            body.texOffs(U_DARK, V_DARK).addBox(-4.52F, -0.25F, -2.52F, 9.04F, 1.15F, 5.04F);
            body.texOffs(U_DARK, V_DARK).addBox(-4.52F, 10.75F, -2.52F, 9.04F, 1.35F, 5.04F);
            body.texOffs(U_METAL, V_METAL).addBox(-1.15F, 10.65F, -2.78F, 2.30F, 1.45F, 0.45F);
            // Recessed chest biometric monitor bezel (ONLY on chest!)
            body.texOffs(U_DARK, V_DARK).addBox(-1.75F, 2.85F, -2.82F, 3.50F, 2.25F, 0.50F);
            // Mission patch on upper left chest
            body.texOffs(U_PATCH, V_PATCH).addBox(2.20F, 1.55F, -2.54F, 1.55F, 1.55F, 0.22F);

            if (tier == SpaceSuitTier.IVA_FLIGHT) {
                // SpaceX Dragon sculpted dark contour side panels, chest piping & sleek rear spine (ZERO backpack!)
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-4.52F, 1.4F, -1.9F, 0.35F, 9.0F, 3.8F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(4.17F, 1.4F, -1.9F, 0.35F, 9.0F, 3.8F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-2.35F, 1.0F, -2.52F, 0.45F, 9.8F, 0.22F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(1.90F, 1.0F, -2.52F, 0.45F, 9.8F, 0.22F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-1.10F, 1.0F, 2.30F, 2.20F, 9.6F, 0.38F);
            } else {
                // NASA OCSS Rescue Orange: 3D reflective silver V-harness bands, chest gauge + horizontal lumbar bailout bottle
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-3.65F, 0.85F, -2.58F, 1.05F, 9.9F, 0.30F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(2.60F, 0.85F, -2.58F, 1.05F, 9.9F, 0.30F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-4.50F, 7.65F, -2.54F, 9.00F, 0.95F, 5.08F);
                body.texOffs(U_GAUGE, V_GAUGE).addBox(-3.55F, 3.05F, -2.80F, 1.45F, 1.45F, 0.40F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(2.25F, 3.45F, -2.80F, 1.10F, 1.00F, 0.40F);
                // Compact horizontal silver lumbar bailout cylinder (NO full PLSS backpack!)
                body.texOffs(U_METAL, V_METAL).addBox(-3.25F, 8.15F, 2.40F, 6.50F, 2.35F, 2.35F);
                body.texOffs(U_DARK, V_DARK).addBox(-2.05F, 7.95F, 2.28F, 0.75F, 2.75F, 2.55F);
                body.texOffs(U_DARK, V_DARK).addBox(1.30F, 7.95F, 2.28F, 0.75F, 2.75F, 2.55F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(3.15F, 8.75F, 3.00F, 0.55F, 1.15F, 1.15F);
            }
        } else {
            // Bulky ("gordo") pressurized EVA Hard Upper Torso (HUT) with layered 3D breastplate, DCM, gauges, valves & PLSS
            float tw = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 10.6F : 9.8F;
            float td = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 6.8F : 6.0F;
            float halfW = tw * 0.5F;
            float halfD = td * 0.5F;

            // Core pressurized HUT shell
            body.texOffs(U_PRIMARY, V_PRIMARY).addBox(-halfW, -0.25F, -halfD, tw, 12.4F, td);
            // Layered armored pectoral / shoulder yoke relief plates
            body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-halfW - 0.15F, -0.35F, -halfD - 0.25F, tw + 0.30F, 2.65F, td + 0.50F);
            // Heavy machined waist disconnect clamp ring + corrugated waist flex bellows
            body.texOffs(U_BELLOWS, V_BELLOWS).addBox(-halfW + 0.25F, 8.85F, -halfD - 0.10F, tw - 0.50F, 2.05F, td + 0.20F);
            body.texOffs(U_METAL, V_METAL).addBox(-halfW - 0.20F, 10.65F, -halfD - 0.25F, tw + 0.40F, 1.55F, td + 0.50F);

            // Protruding Chest Display & Control Module (DCM) bezel + flanking valves/gauges
            float dcmZ = -(halfD + 1.40F);
            body.texOffs(U_DARK, V_DARK).addBox(-2.45F, 2.55F, dcmZ, 4.90F, 3.30F, 1.50F);
            body.texOffs(U_METAL, V_METAL).addBox(-2.60F, 2.40F, dcmZ + 0.35F, 5.20F, 0.35F, 1.25F);
            body.texOffs(U_METAL, V_METAL).addBox(-2.60F, 5.75F, dcmZ + 0.35F, 5.20F, 0.35F, 1.25F);
            // Mission patch on upper right chest
            body.texOffs(U_PATCH, V_PATCH).addBox(halfW - 2.35F, 0.55F, -halfD - 0.38F, 1.80F, 1.60F, 0.25F);

            // Anchored side umbilical hoses bridging chest DCM around flanks into PLSS
            body.texOffs(U_BELLOWS, V_BELLOWS).addBox(-halfW - 0.65F, 3.65F, -halfD + 0.6F, 0.90F, 1.45F, td + 1.8F);
            body.texOffs(U_BELLOWS, V_BELLOWS).addBox(halfW - 0.25F, 3.65F, -halfD + 0.6F, 0.90F, 1.45F, td + 1.8F);

            if (tier == SpaceSuitTier.EVA_ORBITAL) {
                // AxEMU: flanking gauge + red purge valve + multi-part white/blue PLSS with louvers & twin O2 tanks
                body.texOffs(U_GAUGE, V_GAUGE).addBox(-4.35F, 3.15F, -halfD - 0.75F, 1.65F, 1.65F, 0.85F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(2.75F, 3.65F, -halfD - 0.85F, 1.25F, 1.15F, 0.90F);
                // PLSS main housing + upper cooling louvers + twin machined vertical tanks + whip antenna
                body.texOffs(U_PRIMARY, V_PRIMARY).addBox(-4.35F, 0.35F, halfD, 8.70F, 10.60F, 3.60F);
                body.texOffs(U_ACCENT, V_ACCENT).addBox(-4.50F, 0.20F, halfD + 0.40F, 9.00F, 2.25F, 3.45F);
                body.texOffs(U_LOUVRES, V_LOUVRES).addBox(-3.55F, 2.75F, halfD + 3.25F, 7.10F, 2.60F, 0.75F);
                body.texOffs(U_METAL, V_METAL).addBox(-3.75F, 5.55F, halfD + 3.10F, 2.95F, 5.10F, 1.65F);
                body.texOffs(U_METAL, V_METAL).addBox(0.80F, 5.55F, halfD + 3.10F, 2.95F, 5.10F, 1.65F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(-0.65F, 7.65F, halfD + 3.55F, 1.30F, 1.30F, 0.75F);
                body.texOffs(U_METAL, V_METAL).addBox(-3.65F, -4.40F, halfD + 2.20F, 0.40F, 4.90F, 0.40F);
            } else if (tier == SpaceSuitTier.EVA_CRYO_THERMAL) {
                // xEMU / Z-2: white breastplate trim, glowing cyan EL-wire chevron ribs, twin cryo tanks + heat exchanger
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-halfW - 0.22F, 2.15F, -halfD - 0.36F, tw + 0.44F, 0.45F, 0.25F);
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-halfW - 0.22F, 7.95F, -halfD - 0.36F, tw + 0.44F, 0.45F, 0.25F);
                body.texOffs(U_GAUGE, V_GAUGE).addBox(-4.45F, 3.15F, -halfD - 0.80F, 1.70F, 1.70F, 0.90F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(2.85F, 3.65F, -halfD - 0.85F, 1.25F, 1.15F, 0.90F);
                // PLSS with central radiator louvers flanked by twin insulated white cryo cylinders
                body.texOffs(U_DARK, V_DARK).addBox(-4.60F, 0.25F, halfD, 9.20F, 10.80F, 3.80F);
                body.texOffs(U_LOUVRES, V_LOUVRES).addBox(-2.10F, 1.25F, halfD + 3.45F, 4.20F, 8.60F, 0.75F);
                body.texOffs(U_WHITE, V_WHITE).addBox(-4.75F, 0.85F, halfD + 2.65F, 2.55F, 9.40F, 2.25F);
                body.texOffs(U_WHITE, V_WHITE).addBox(2.20F, 0.85F, halfD + 2.65F, 2.55F, 9.40F, 2.25F);
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-4.88F, 2.20F, halfD + 3.45F, 0.30F, 6.80F, 0.55F);
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(4.58F, 2.20F, halfD + 3.45F, 0.30F, 6.80F, 0.55F);
            } else if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                // AX-5 / Exosuit ADS: heavy riveted titanium carapace, yellow/black hazard bumpers, twin gauges, massive twin pressure tanks + roll-cage!
                body.texOffs(U_HAZARD, V_HAZARD).addBox(-halfW - 0.30F, 6.85F, -halfD - 0.35F, tw + 0.60F, 1.45F, td + 0.70F);
                body.texOffs(U_GAUGE, V_GAUGE).addBox(-4.85F, 3.05F, -halfD - 1.15F, 2.00F, 2.00F, 1.20F);
                body.texOffs(U_GAUGE, V_GAUGE).addBox(2.85F, 3.05F, -halfD - 1.15F, 2.00F, 2.00F, 1.20F);
                body.texOffs(U_RED_VALVE, V_RED_VALVE).addBox(-0.85F, 6.10F, -halfD - 1.05F, 1.70F, 1.10F, 0.90F);
                // Massive twin-tank hyperbaric PLSS + welded yellow roll-cage frame
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-4.90F, 0.00F, halfD, 9.80F, 11.40F, 4.40F);
                body.texOffs(U_LOUVRES, V_LOUVRES).addBox(-1.60F, 1.20F, halfD + 4.10F, 3.20F, 8.80F, 0.75F);
                body.texOffs(U_METAL, V_METAL).addBox(-4.85F, 0.60F, halfD + 3.10F, 3.20F, 9.80F, 2.70F);
                body.texOffs(U_METAL, V_METAL).addBox(1.65F, 0.60F, halfD + 3.10F, 3.20F, 9.80F, 2.70F);
                // Top & side yellow protective roll-cage bars around PLSS
                body.texOffs(U_ACCENT, V_ACCENT).addBox(-5.30F, -0.85F, halfD + 0.40F, 10.60F, 0.90F, 0.90F);
                body.texOffs(U_ACCENT, V_ACCENT).addBox(-5.30F, -0.85F, halfD + 4.90F, 10.60F, 0.90F, 0.90F);
                body.texOffs(U_ACCENT, V_ACCENT).addBox(-5.30F, -0.85F, halfD + 0.40F, 0.90F, 12.20F, 0.90F);
                body.texOffs(U_ACCENT, V_ACCENT).addBox(4.40F, -0.85F, halfD + 0.40F, 0.90F, 12.20F, 0.90F);
            } else {
                // Mk.IV Deep-Space: sculpted titanium-white chest armor over dark carbon, glowing violet core + sleek carbon reactor PLSS
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-halfW - 0.15F, 0.45F, -halfD - 0.40F, 3.15F, 4.60F, 0.65F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(halfW - 3.00F, 0.45F, -halfD - 0.40F, 3.15F, 4.60F, 0.65F);
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-0.45F, 6.25F, -halfD - 0.35F, 0.90F, 2.60F, 0.30F);
                // Compact high-density carbon reactor PLSS with glowing violet spine
                body.texOffs(U_CARBON, V_CARBON).addBox(-4.35F, 0.35F, halfD, 8.70F, 10.40F, 3.80F);
                body.texOffs(U_SECONDARY, V_SECONDARY).addBox(-4.50F, 0.20F, halfD + 0.30F, 9.00F, 2.00F, 3.60F);
                body.texOffs(U_LOUVRES, V_LOUVRES).addBox(-3.60F, 2.40F, halfD + 3.45F, 7.20F, 7.40F, 0.65F);
                body.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-0.75F, 2.20F, halfD + 3.85F, 1.50F, 7.60F, 0.45F);
            }
        }

        PartDefinition bodyPart = root.addOrReplaceChild("body_shell", body, PartPose.ZERO);
        if (tier == SpaceSuitTier.EVA_MK4_DEEP_SPACE) {
            float wingZ = 6.45F;
            bodyPart.addOrReplaceChild("wing_ul",
                    CubeListBuilder.create()
                            .texOffs(U_CARBON, V_CARBON).addBox(0.0F, -0.85F, -0.35F, 7.4F, 1.85F, 0.65F)
                            .texOffs(U_LOUVRES, V_LOUVRES).addBox(0.9F, -0.60F, -0.42F, 5.6F, 1.25F, 0.78F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(1.2F, -0.25F, -0.48F, 5.0F, 0.45F, 0.90F),
                    PartPose.offset(3.8F, 2.5F, wingZ));
            bodyPart.addOrReplaceChild("wing_ur",
                    CubeListBuilder.create()
                            .texOffs(U_CARBON, V_CARBON).addBox(-7.4F, -0.85F, -0.35F, 7.4F, 1.85F, 0.65F)
                            .texOffs(U_LOUVRES, V_LOUVRES).addBox(-6.5F, -0.60F, -0.42F, 5.6F, 1.25F, 0.78F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-6.2F, -0.25F, -0.48F, 5.0F, 0.45F, 0.90F),
                    PartPose.offset(-3.8F, 2.5F, wingZ));
            bodyPart.addOrReplaceChild("wing_ll",
                    CubeListBuilder.create()
                            .texOffs(U_CARBON, V_CARBON).addBox(0.0F, -0.70F, -0.30F, 5.8F, 1.50F, 0.55F)
                            .texOffs(U_LOUVRES, V_LOUVRES).addBox(0.8F, -0.48F, -0.38F, 4.3F, 1.00F, 0.70F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(1.0F, -0.20F, -0.44F, 3.8F, 0.38F, 0.82F),
                    PartPose.offset(3.7F, 6.2F, wingZ));
            bodyPart.addOrReplaceChild("wing_lr",
                    CubeListBuilder.create()
                            .texOffs(U_CARBON, V_CARBON).addBox(-5.8F, -0.70F, -0.30F, 5.8F, 1.50F, 0.55F)
                            .texOffs(U_LOUVRES, V_LOUVRES).addBox(-5.1F, -0.48F, -0.38F, 4.3F, 1.00F, 0.70F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-4.8F, -0.20F, -0.44F, 3.8F, 0.38F, 0.82F),
                    PartPose.offset(-3.7F, 6.2F, wingZ));
        }

        // NASA SAFER cold-gas RCS module mounted cleanly around/beneath the PLSS on ALL 4 EVA tiers
        if (!iva) {
            float rcsBackZ = (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) ? 7.45F : 6.15F;
            bodyPart.addOrReplaceChild("rcs_pod",
                    CubeListBuilder.create()
                            // Lower SAFER wrap-around chassis & twin GN2 cylinders
                            .texOffs(U_CARBON, V_CARBON).addBox(-4.6F, 8.2F, rcsBackZ - 1.5F, 9.2F, 2.8F, 2.0F)
                            .texOffs(U_METAL, V_METAL).addBox(-5.4F, 2.0F, rcsBackZ - 1.1F, 1.4F, 7.2F, 1.6F)
                            .texOffs(U_METAL, V_METAL).addBox(4.0F, 2.0F, rcsBackZ - 1.1F, 1.4F, 7.2F, 1.6F)
                            // 4 Corner quad-thruster nozzle pods with subtle cyan/emissive status rings
                            .texOffs(U_DARK, V_DARK).addBox(-5.8F, 0.6F, rcsBackZ - 0.6F, 1.5F, 1.5F, 1.5F)
                            .texOffs(U_DARK, V_DARK).addBox(4.3F, 0.6F, rcsBackZ - 0.6F, 1.5F, 1.5F, 1.5F)
                            .texOffs(U_DARK, V_DARK).addBox(-5.8F, 8.6F, rcsBackZ - 0.6F, 1.5F, 1.5F, 1.5F)
                            .texOffs(U_DARK, V_DARK).addBox(4.3F, 8.6F, rcsBackZ - 0.6F, 1.5F, 1.5F, 1.5F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-5.55F, 0.85F, rcsBackZ + 0.55F, 1.0F, 1.0F, 0.5F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(4.55F, 0.85F, rcsBackZ + 0.55F, 1.0F, 1.0F, 0.5F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(-5.55F, 8.85F, rcsBackZ + 0.55F, 1.0F, 1.0F, 0.5F)
                            .texOffs(U_EMISSIVE, V_EMISSIVE).addBox(4.55F, 8.85F, rcsBackZ + 0.55F, 1.0F, 1.0F, 0.5F),
                    PartPose.ZERO);
        }
    }

    private static void buildArms(PartDefinition root, SpaceSuitTier tier, boolean iva, boolean slimArms) {
        if (iva) {
            // Slim skin-aligned Steve (4.75) / Alex (3.75) with sculpted elbow bellows, silver wrist locks & dark gloves
            float armW = slimArms ? 3.76F : 4.76F;
            float rx = slimArms ? -2.38F : -3.38F;
            float lx = -1.38F;
            for (int side = 0; side < 2; side++) {
                boolean right = (side == 0);
                float ax = right ? rx : lx;
                CubeListBuilder arm = CubeListBuilder.create();
                // Upper arm shell + shoulder cap stripe
                arm.texOffs(U_PRIMARY, V_PRIMARY).addBox(ax, -2.35F, -2.38F, armW, 5.20F, 4.76F);
                arm.texOffs(U_SECONDARY, V_SECONDARY).addBox(ax - 0.10F, -1.65F, -2.48F, armW + 0.20F, 1.00F, 4.96F);
                // Corrugated dark elbow bellows
                arm.texOffs(U_BELLOWS, V_BELLOWS).addBox(ax - 0.05F, 2.85F, -2.42F, armW + 0.10F, 2.25F, 4.84F);
                // Forearm shell + machined silver wrist disconnect ring + dark flight gloves
                arm.texOffs(U_PRIMARY, V_PRIMARY).addBox(ax, 5.10F, -2.38F, armW, 2.25F, 4.76F);
                arm.texOffs(U_METAL, V_METAL).addBox(ax - 0.14F, 7.20F, -2.52F, armW + 0.28F, 0.72F, 5.04F);
                arm.texOffs(U_DARK, V_DARK).addBox(ax - 0.05F, 7.90F, -2.42F, armW + 0.10F, 2.30F, 4.84F);
                // Shoulder patch on outer sleeve
                float patchX = right ? (ax - 0.16F) : (ax + armW - 0.06F);
                arm.texOffs(U_PATCH, V_PATCH).addBox(patchX, -0.35F, -0.80F, 0.22F, 1.55F, 1.60F);

                root.addOrReplaceChild(right ? "right_arm" : "left_arm", arm,
                        PartPose.offset(right ? -5.0F : 5.0F, 2.0F, 0.0F));
            }
        } else {
            // Bulky multi-segment EVA pressurized arms: shoulder pauldron + scye bearing + upper arm + bellows + forearm + wrist ring + heavy gloves
            float armW = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 5.80F : 5.30F;
            float armD = armW;
            for (int side = 0; side < 2; side++) {
                boolean right = (side == 0);
                float ax = right ? (-armW + 1.15F) : -1.15F;
                CubeListBuilder arm = CubeListBuilder.create();

                // 1. Armored shoulder pauldron + rotary scye bearing ring
                int pauldronU = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? U_HAZARD
                        : (tier == SpaceSuitTier.EVA_MK4_DEEP_SPACE ? U_SECONDARY : U_ACCENT);
                int pauldronV = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? V_HAZARD
                        : (tier == SpaceSuitTier.EVA_MK4_DEEP_SPACE ? V_SECONDARY : V_ACCENT);
                arm.texOffs(pauldronU, pauldronV).addBox(ax - 0.35F, -2.95F, -armD * 0.5F - 0.35F, armW + 0.70F, 2.35F, armD + 0.70F);
                arm.texOffs(U_METAL, V_METAL).addBox(ax - 0.20F, -0.75F, -armD * 0.5F - 0.20F, armW + 0.40F, 0.85F, armD + 0.40F);

                // 2. Upper arm pressurized shell
                arm.texOffs(U_PRIMARY, V_PRIMARY).addBox(ax, 0.10F, -armD * 0.5F, armW, 2.80F, armD);

                // 3. Corrugated rotary elbow bellows + armored elbow ring
                arm.texOffs(U_BELLOWS, V_BELLOWS).addBox(ax - 0.12F, 2.85F, -armD * 0.5F - 0.12F, armW + 0.24F, 2.20F, armD + 0.24F);
                if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                    // AX-5 rotary titanium bearing collar
                    arm.texOffs(U_METAL, V_METAL).addBox(ax - 0.32F, 3.45F, -armD * 0.5F - 0.32F, armW + 0.64F, 1.00F, armD + 0.64F);
                }

                // 4. Forearm shell + cuff telemetry pad + machined silver wrist lock ring
                arm.texOffs(U_PRIMARY, V_PRIMARY).addBox(ax, 5.00F, -armD * 0.5F, armW, 2.35F, armD);
                if (!right) {
                    // Left wrist checklist / telemetry cuff
                    arm.texOffs(U_DARK, V_DARK).addBox(ax + armW - 0.15F, 5.35F, -1.25F, 0.55F, 1.75F, 2.50F);
                }
                arm.texOffs(U_METAL, V_METAL).addBox(ax - 0.25F, 7.25F, -armD * 0.5F - 0.25F, armW + 0.50F, 0.90F, armD + 0.50F);

                // 5. Heavy armored EVA pressure gloves
                arm.texOffs(U_DARK, V_DARK).addBox(ax - 0.08F, 8.10F, -armD * 0.5F - 0.08F, armW + 0.16F, 2.40F, armD + 0.16F);

                // Tier-specific emissive/trim accents on arms
                if (tier == SpaceSuitTier.EVA_CRYO_THERMAL) {
                    float elX = right ? (ax - 0.22F) : (ax + armW - 0.06F);
                    arm.texOffs(U_EMISSIVE, V_EMISSIVE).addBox(elX, 0.25F, -0.45F, 0.28F, 6.80F, 0.90F);
                }

                root.addOrReplaceChild(right ? "right_arm" : "left_arm", arm,
                        PartPose.offset(right ? -5.0F : 5.0F, 2.0F, 0.0F));
            }
        }
    }

    private static void buildLegsAndBoots(PartDefinition root, SpaceSuitTier tier, boolean iva) {
        float legInf = iva ? 0.38F : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 0.95F : 0.72F);
        float bootInf = iva ? 0.52F : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 1.15F : 0.95F);

        for (int side = 0; side < 2; side++) {
            boolean right = (side == 0);
            CubeListBuilder leg = CubeListBuilder.create();
            // Upper thigh shell
            leg.texOffs(U_PRIMARY, V_PRIMARY).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(legInf));
            // Outer thigh cargo/utility pocket (3D relief!)
            float pocketX = right ? (-2.35F - legInf) : (1.75F + legInf);
            leg.texOffs(U_SECONDARY, V_SECONDARY).addBox(pocketX, 1.45F, -1.45F, 0.65F, 2.80F, 2.90F);
            // Corrugated knee bellows + protruding 3D armored kneepad
            leg.texOffs(U_BELLOWS, V_BELLOWS).addBox(-2.0F, 4.35F, -2.0F, 4.0F, 2.25F, 4.0F, new CubeDeformation(legInf + 0.05F));
            int kneeU = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? U_ACCENT : U_DARK;
            int kneeV = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? V_ACCENT : V_DARK;
            leg.texOffs(kneeU, kneeV).addBox(-1.85F, 4.35F, -2.55F - legInf, 3.70F, 2.35F, 0.75F);
            // Lower shin above boot
            leg.texOffs(U_PRIMARY, V_PRIMARY).addBox(-2.0F, 6.50F, -2.0F, 4.0F, 1.85F, 4.0F, new CubeDeformation(legInf));

            root.addOrReplaceChild(right ? "right_leg" : "left_leg", leg,
                    PartPose.offset(right ? -1.9F : 1.9F, 12.0F, 0.0F));

            CubeListBuilder boot = CubeListBuilder.create();
            // Machined ankle lock cuff ring
            boot.texOffs(U_METAL, V_METAL).addBox(-2.0F, 7.25F, -2.0F, 4.0F, 0.95F, 4.0F, new CubeDeformation(bootInf + 0.10F));
            // Armored boot upper
            boot.texOffs(U_SECONDARY, V_SECONDARY).addBox(-2.0F, 8.15F, -2.0F, 4.0F, 2.55F, 4.0F, new CubeDeformation(bootInf));
            // Protruding armored toe-cap
            int toeU = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? U_HAZARD : U_DARK;
            int toeV = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? V_HAZARD : V_DARK;
            boot.texOffs(toeU, toeV).addBox(-2.0F - bootInf * 0.85F, 9.15F, -3.15F - bootInf, 4.0F + bootInf * 1.7F, 1.85F, 1.45F);
            // Thick vulcanized space-boot tread sole
            boot.texOffs(U_TREAD, V_TREAD).addBox(-2.0F - bootInf, 10.65F, -3.25F - bootInf, 4.0F + bootInf * 2.0F, 1.45F, 5.65F + bootInf * 2.0F);

            root.addOrReplaceChild(right ? "right_boot" : "left_boot", boot,
                    PartPose.offset(right ? -1.9F : 1.9F, 12.0F, 0.0F));
        }
    }
}
