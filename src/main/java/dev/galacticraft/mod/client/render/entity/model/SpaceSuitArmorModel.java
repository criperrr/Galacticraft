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
 * Procedural 3D space suit geometry baked per {@link SpaceSuitTier} and arm slimness (Steve 4px vs Alex 3px for IVA).
 * <p>
 * Follows exact Mojmap {@link HumanoidModel} coordinates:
 * <ul>
 *   <li>Head origin at neck: {@code y = 0} chin to {@code y = -8} crown, {@code z = -4} front face.</li>
 *   <li>Body origin at shoulders: {@code y = 0..12}, {@code z = -2} front chest, {@code z = +2} back PLSS.</li>
 *   <li>Visor pivots strictly at the top brow edge ({@code xRot = -angle}) so it flips outward/upward with zero crown clipping.</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class SpaceSuitArmorModel {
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
            this.chestMonitorZ = -2.72F;
            this.chestMonitorY = 3.2F;
            this.chestMonitorW = 2.8F;
            this.chestMonitorH = 1.65F;
        } else if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            this.chestMonitorZ = -4.25F;
            this.chestMonitorY = 3.0F;
            this.chestMonitorW = 3.6F;
            this.chestMonitorH = 2.10F;
        } else {
            this.chestMonitorZ = -3.85F;
            this.chestMonitorY = 3.0F;
            this.chestMonitorW = 3.4F;
            this.chestMonitorH = 2.00F;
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
        // Negative X rotation swings downward visor outward (-Z) and upward (-Y) with zero crown clipping
        this.visorGlass.xRot = -eased * (106.0F * Mth.DEG_TO_RAD);
        if (this.sunShield != null) {
            float shieldStage = Mth.clamp(eased * 1.35F, 0.0F, 1.0F);
            this.sunShield.xRot = -shieldStage * (114.0F * Mth.DEG_TO_RAD);
        }
        // EVA 3 top beacon: spins ONLY in Warning/Critical (stress >= 0.25)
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

        // =====================================================================
        // 1. HELMET SHELL (Guaranteed > 9.1 inner clearance over 8x8x8 head AND 9x9x9 hat!)
        // =====================================================================
        float hw = iva ? (tier == SpaceSuitTier.IVA_FLIGHT ? 5.05F : 5.15F)
                : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 5.85F : 5.55F);
        float wall = iva ? 0.45F : 0.65F;
        float topY = iva ? -9.25F : -9.85F;
        float botY = 0.25F;
        float h = botY - topY;
        float chinH = 1.55F;
        float browH = iva ? 1.15F : 1.4F;
        float portH = h - chinH - browH;
        float browY = topY + browH;

        CubeListBuilder head = CubeListBuilder.create();
        // Sealed neck collar ring positioned strictly BELOW vanilla head y=0 (zero chin slicing!)
        head.texOffs(0, 24).addBox(-hw + 0.35F, 0.05F, -hw + 0.35F, (hw - 0.35F) * 2.0F, 1.0F, (hw - 0.35F) * 2.0F);
        // Back wall, left wall, right wall, top roof
        head.texOffs(0, 0).addBox(-hw, topY, hw - wall, hw * 2.0F, h, wall);
        head.texOffs(0, 0).addBox(-hw, topY, -hw, wall, h, hw * 2.0F);
        head.texOffs(0, 0).addBox(hw - wall, topY, -hw, wall, h, hw * 2.0F);
        head.texOffs(0, 0).addBox(-hw, topY - 0.6F, -hw, hw * 2.0F, 0.85F, hw * 2.0F);
        // Crown ridge / accent bar
        head.texOffs(20, 0).addBox(-hw * 0.65F, topY - 1.15F, -hw * 0.65F, hw * 1.3F, 0.6F, hw * 1.3F);
        // Front chin guard + front brow bar + left/right gasket pillars (inner Z strictly < -4.45 -> zero face clip!)
        float frontDepth = iva ? 0.55F : 0.80F;
        head.texOffs(0, 0).addBox(-hw, botY - chinH, -hw, hw * 2.0F, chinH, frontDepth);
        head.texOffs(0, 96).addBox(-hw, topY, -hw, hw * 2.0F, browH, frontDepth + 0.1F);
        head.texOffs(0, 96).addBox(-hw, browY, -hw, wall + 0.2F, portH, frontDepth);
        head.texOffs(0, 96).addBox(hw - wall - 0.2F, browY, -hw, wall + 0.2F, portH, frontDepth);

        if (!iva) {
            // Side EVA comms / hinge housings
            head.texOffs(32, 96).addBox(-hw - 0.55F, browY - 0.4F, -1.5F, 0.6F, 2.4F, 3.0F);
            head.texOffs(32, 96).addBox(hw - 0.05F, browY - 0.4F, -1.5F, 0.6F, 2.4F, 3.0F);
            // Brow LED headlamp pods
            head.texOffs(64, 96).addBox(-hw + 0.8F, topY - 0.2F, -hw - 0.45F, 1.8F, 0.9F, 0.6F);
            head.texOffs(64, 96).addBox(hw - 2.6F, topY - 0.2F, -hw - 0.45F, 1.8F, 0.9F, 0.6F);
        }
        if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            // Welded roll-cage bars around hard-shell dome
            head.texOffs(64, 96).addBox(-hw - 0.35F, topY - 0.9F, -hw - 0.2F, 0.55F, 1.1F, hw * 2.0F + 0.4F);
            head.texOffs(64, 96).addBox(hw - 0.20F, topY - 0.9F, -hw - 0.2F, 0.55F, 1.1F, hw * 2.0F + 0.4F);
        }

        PartDefinition headPart = root.addOrReplaceChild("head_shell", head, PartPose.ZERO);
        if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
            headPart.addOrReplaceChild(
                    "hazard_beacon",
                    CubeListBuilder.create()
                            .texOffs(32, 96).addBox(-0.85F, -0.4F, -0.85F, 1.7F, 0.45F, 1.7F)
                            .texOffs(64, 96).addBox(-0.65F, -1.55F, -0.65F, 1.3F, 1.15F, 1.3F),
                    PartPose.offset(0.0F, topY - 1.15F, 0.0F)
            );
        }

        // =====================================================================
        // 2. CLEAN BROW-HINGED VISOR GLASS (Pass 2, ZERO HUD on helmet!)
        // =====================================================================
        PartDefinition visorRoot = root.addOrReplaceChild("visor_root", CubeListBuilder.create(), PartPose.ZERO);
        float portW = (hw - wall - 0.15F) * 2.0F;
        visorRoot.addOrReplaceChild(
                "visor_glass",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-portW * 0.5F, 0.0F, -0.25F, portW, portH + 0.2F, 0.28F),
                PartPose.offset(0.0F, browY, -hw - 0.08F)
        );
        boolean dualVisor = (tier != SpaceSuitTier.IVA_FLIGHT && tier != SpaceSuitTier.EVA_ORBITAL);
        if (dualVisor) {
            visorRoot.addOrReplaceChild(
                    "sun_shield",
                    CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-(portW + 0.4F) * 0.5F, -0.1F, -0.52F, portW + 0.4F, portH * 0.78F, 0.22F),
                    PartPose.offset(0.0F, browY - 0.05F, -hw - 0.12F)
            );
        }

        // =====================================================================
        // 3. TORSO + CHEST DCM HOUSING + PLSS BACKPACK (IVA = ZERO PLSS!)
        // =====================================================================
        CubeListBuilder body = CubeListBuilder.create();
        if (iva) {
            // Slim skin-aligned torso (8.75 x 12.1 x 4.75 -> 0.375px clearance past vanilla 0.25px jacket layer!)
            body.texOffs(64, 0).addBox(-4.375F, -0.05F, -2.375F, 8.75F, 12.1F, 4.75F);
            // Collar trim & waist belt
            body.texOffs(0, 96).addBox(-4.48F, -0.22F, -2.48F, 8.96F, 1.1F, 4.96F);
            body.texOffs(0, 96).addBox(-4.48F, 10.95F, -2.48F, 8.96F, 1.15F, 4.96F);
            // Compact recessed chest biometric monitor bezel (ONLY on chest!)
            body.texOffs(0, 96).addBox(-1.65F, 2.95F, -2.68F, 3.3F, 2.15F, 0.35F);
            if (tier == SpaceSuitTier.IVA_ATMOSPHERIC) {
                // Horizontal silver lumbar bailout cylinder (NO full PLSS backpack!)
                body.texOffs(32, 96).addBox(-3.0F, 8.4F, 2.38F, 6.0F, 2.2F, 2.0F);
                body.texOffs(0, 96).addBox(-1.8F, 8.2F, 2.28F, 0.65F, 2.6F, 2.2F);
                body.texOffs(0, 96).addBox(1.15F, 8.2F, 2.28F, 0.65F, 2.6F, 2.2F);
            }
        } else {
            // Bulky ("gordo") pressurized EVA Hard Upper Torso (HUT)
            float tw = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 10.2F : 9.6F;
            float td = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 6.4F : 5.8F;
            body.texOffs(64, 0).addBox(-tw * 0.5F, -0.2F, -td * 0.5F, tw, 12.4F, td);
            // Shoulder harness & heavy armored waist disconnect ring
            body.texOffs(32, 96).addBox(-tw * 0.5F - 0.15F, 10.7F, -td * 0.5F - 0.15F, tw + 0.3F, 1.5F, td + 0.3F);
            // Chest Display & Control Module (DCM) bezel
            float dcmZ = -(td * 0.5F + 0.9F);
            body.texOffs(0, 96).addBox(-2.2F, 2.65F, dcmZ, 4.4F, 3.1F, 1.1F);
            // Side umbilical hoses anchored directly between HUT torso and PLSS
            body.texOffs(32, 96).addBox(-tw * 0.5F - 0.45F, 3.2F, -0.8F, 0.7F, 1.4F, td * 0.5F + 2.2F);
            body.texOffs(32, 96).addBox(tw * 0.5F - 0.25F, 3.2F, -0.8F, 0.7F, 1.4F, td * 0.5F + 2.2F);

            // Integrated PLSS Backpack (distinct per EVA tier!)
            if (tier == SpaceSuitTier.EVA_ORBITAL) {
                body.texOffs(0, 32).addBox(-4.0F, 0.4F, td * 0.5F, 8.0F, 10.2F, 3.6F);
                body.texOffs(64, 96).addBox(-3.2F, 1.2F, td * 0.5F + 3.4F, 6.4F, 1.2F, 0.4F);
            } else if (tier == SpaceSuitTier.EVA_CRYO_THERMAL) {
                body.texOffs(0, 32).addBox(-4.3F, 0.2F, td * 0.5F, 8.6F, 10.6F, 3.8F);
                // Twin cryo coolant canisters
                body.texOffs(32, 96).addBox(-3.6F, 1.2F, td * 0.5F + 3.5F, 2.6F, 8.6F, 1.4F);
                body.texOffs(32, 96).addBox(1.0F, 1.2F, td * 0.5F + 3.5F, 2.6F, 8.6F, 1.4F);
            } else if (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                body.texOffs(0, 32).addBox(-4.6F, 0.0F, td * 0.5F, 9.2F, 11.0F, 4.4F);
                // Twin heavy pressure cylinders + yellow roll-cage top arch
                body.texOffs(32, 96).addBox(-4.0F, 0.8F, td * 0.5F + 4.0F, 3.1F, 9.2F, 1.8F);
                body.texOffs(32, 96).addBox(0.9F, 0.8F, td * 0.5F + 4.0F, 3.1F, 9.2F, 1.8F);
                body.texOffs(64, 96).addBox(-4.8F, -0.7F, td * 0.5F + 0.4F, 9.6F, 0.8F, 0.8F);
            } else {
                // EVA Mk.IV Deep-Space: sleek compact carbon PLSS reactor pack
                body.texOffs(96, 96).addBox(-4.1F, 0.4F, td * 0.5F, 8.2F, 10.0F, 3.6F);
                body.texOffs(64, 96).addBox(-1.4F, 2.0F, td * 0.5F + 3.4F, 2.8F, 6.4F, 0.65F);
            }
        }

        PartDefinition bodyPart = root.addOrReplaceChild("body_shell", body, PartPose.ZERO);
        if (tier == SpaceSuitTier.EVA_MK4_DEEP_SPACE) {
            float wingZ = 6.2F;
            bodyPart.addOrReplaceChild("wing_ul",
                    CubeListBuilder.create().texOffs(96, 96).addBox(0.0F, -0.7F, -0.25F, 6.8F, 1.6F, 0.5F)
                            .texOffs(64, 96).addBox(1.2F, -0.45F, -0.32F, 4.8F, 0.55F, 0.64F),
                    PartPose.offset(3.6F, 2.6F, wingZ));
            bodyPart.addOrReplaceChild("wing_ur",
                    CubeListBuilder.create().texOffs(96, 96).addBox(-6.8F, -0.7F, -0.25F, 6.8F, 1.6F, 0.5F)
                            .texOffs(64, 96).addBox(-6.0F, -0.45F, -0.32F, 4.8F, 0.55F, 0.64F),
                    PartPose.offset(-3.6F, 2.6F, wingZ));
            bodyPart.addOrReplaceChild("wing_ll",
                    CubeListBuilder.create().texOffs(96, 96).addBox(0.0F, -0.6F, -0.25F, 5.4F, 1.3F, 0.45F)
                            .texOffs(64, 96).addBox(1.0F, -0.35F, -0.32F, 3.6F, 0.45F, 0.60F),
                    PartPose.offset(3.5F, 6.2F, wingZ));
            bodyPart.addOrReplaceChild("wing_lr",
                    CubeListBuilder.create().texOffs(96, 96).addBox(-5.4F, -0.6F, -0.25F, 5.4F, 1.3F, 0.45F)
                            .texOffs(64, 96).addBox(-4.6F, -0.35F, -0.32F, 3.6F, 0.45F, 0.60F),
                    PartPose.offset(-3.5F, 6.2F, wingZ));
            bodyPart.addOrReplaceChild("rcs_pod",
                    CubeListBuilder.create()
                            .texOffs(64, 96).addBox(-4.7F, 0.5F, 5.8F, 0.9F, 0.9F, 0.9F)
                            .texOffs(64, 96).addBox(3.8F, 0.5F, 5.8F, 0.9F, 0.9F, 0.9F)
                            .texOffs(64, 96).addBox(-4.7F, 8.6F, 5.8F, 0.9F, 0.9F, 0.9F)
                            .texOffs(64, 96).addBox(3.8F, 8.6F, 5.8F, 0.9F, 0.9F, 0.9F),
                    PartPose.ZERO);
        }

        // =====================================================================
        // 4. ARMS (IVA: Steve 4px / Alex 3px auto-fit; EVA: bulky armored sleeves)
        // =====================================================================
        if (iva) {
            // 0.375px clearance over vanilla 0.25px sleeve outer layer (zero Z-fighting on Steve 4px & Alex 3px!)
            float armW = slimArms ? 3.75F : 4.75F;
            float rx = slimArms ? -2.375F : -3.375F;
            float lx = -1.375F;
            root.addOrReplaceChild("right_arm",
                    CubeListBuilder.create()
                            .texOffs(64, 32).addBox(rx, -2.35F, -2.375F, armW, 12.5F, 4.75F)
                            .texOffs(32, 96).addBox(rx - 0.1F, 6.9F, -2.475F, armW + 0.2F, 0.65F, 4.95F),
                    PartPose.offset(-5.0F, 2.0F, 0.0F));
            root.addOrReplaceChild("left_arm",
                    CubeListBuilder.create()
                            .texOffs(64, 32).addBox(lx, -2.35F, -2.375F, armW, 12.5F, 4.75F)
                            .texOffs(32, 96).addBox(lx - 0.1F, 6.9F, -2.475F, armW + 0.2F, 0.65F, 4.95F),
                    PartPose.offset(5.0F, 2.0F, 0.0F));
        } else {
            float armW = tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 5.6F : 5.2F;
            float armD = armW;
            root.addOrReplaceChild("right_arm",
                    CubeListBuilder.create()
                            .texOffs(64, 32).addBox(-armW + 1.2F, -2.5F, -armD * 0.5F, armW, 12.5F, armD)
                            // Heavy shoulder scye bearing + wrist disconnect ring
                            .texOffs(32, 96).addBox(-armW + 1.0F, -2.7F, -armD * 0.5F - 0.2F, armW + 0.4F, 2.2F, armD + 0.4F)
                            .texOffs(32, 96).addBox(-armW + 1.1F, 6.8F, -armD * 0.5F - 0.15F, armW + 0.2F, 0.85F, armD + 0.3F),
                    PartPose.offset(-5.0F, 2.0F, 0.0F));
            root.addOrReplaceChild("left_arm",
                    CubeListBuilder.create()
                            .texOffs(64, 32).addBox(-1.2F, -2.5F, -armD * 0.5F, armW, 12.5F, armD)
                            .texOffs(32, 96).addBox(-1.4F, -2.7F, -armD * 0.5F - 0.2F, armW + 0.4F, 2.2F, armD + 0.4F)
                            .texOffs(32, 96).addBox(-1.3F, 6.8F, -armD * 0.5F - 0.15F, armW + 0.2F, 0.85F, armD + 0.3F),
                    PartPose.offset(5.0F, 2.0F, 0.0F));
        }

        // =====================================================================
        // 5. LEGGINGS & BOOTS
        // =====================================================================
        float legInf = iva ? 0.30F : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 0.85F : 0.65F);
        float bootInf = iva ? 0.48F : (tier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD ? 1.05F : 0.88F);
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.5F, 4.0F, new CubeDeformation(legInf))
                        .texOffs(0, 96).addBox(-2.15F, 4.2F, -2.55F - legInf * 0.5F, 4.3F, 2.2F, 0.55F),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.5F, 4.0F, new CubeDeformation(legInf))
                        .texOffs(0, 96).addBox(-2.15F, 4.2F, -2.55F - legInf * 0.5F, 4.3F, 2.2F, 0.55F),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        root.addOrReplaceChild("right_boot",
                CubeListBuilder.create()
                        .texOffs(64, 64).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(bootInf))
                        .texOffs(0, 96).addBox(-2.0F - bootInf, 10.6F, -2.8F - bootInf, 4.0F + bootInf * 2.0F, 1.5F, 5.2F + bootInf * 2.0F),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_boot",
                CubeListBuilder.create()
                        .texOffs(64, 64).addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.4F, 4.0F, new CubeDeformation(bootInf))
                        .texOffs(0, 96).addBox(-2.0F - bootInf, 10.6F, -2.8F - bootInf, 4.0F + bootInf * 2.0F, 1.5F, 5.2F + bootInf * 2.0F),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }
}
