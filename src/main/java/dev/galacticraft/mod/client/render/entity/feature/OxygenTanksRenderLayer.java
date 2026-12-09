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

package dev.galacticraft.mod.client.render.entity.feature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraft.api.suit.SpaceSuitPiece;
import dev.galacticraft.api.suit.SpaceSuitTier;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.mixin.client.AnimalModelAgeableListModel;
import net.minecraft.client.model.EndermanModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.WitchModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Renders the two equipped oxygen tanks with visibly distinct 3D physical scales (Small, Medium,
 * Large, Infinite) using Galacticraft 5's crisp 32x32 {@code oxygen_tanks.png} texture,
 * mounting cleanly both on standard/IVA torsos and onto the external rear rack of EVA PLSS packs.
 */
public class OxygenTanksRenderLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEXTURE = Constant.id(Constant.GearTexture.OXYGEN_TANKS);
    private final @Nullable ModelPart body;
    private final @Nullable ModelPart tanks;
    private final float baseY;
    private final float baseZ;
    private final float extraXRot;

    public OxygenTanksRenderLayer(RenderLayerParent<T, M> context) {
        super(context);
        float y = context.getModel() instanceof EndermanModel ? 2.0F : 1.0F;
        float z = context.getModel() instanceof IllagerModel || context.getModel() instanceof WitchModel ? 3.01F : 2.01F;
        float xRot = 0.0F;

        if (context.getModel() instanceof SpiderModel model) {
            this.body = model.root().getChild("body1");
            xRot = Mth.HALF_PI;
            y = -5.0F;
            z = 4.01F;
        } else if (context.getModel() instanceof HierarchicalModel<?> model) {
            this.body = model.root().getChild(PartNames.BODY);
        } else if (context.getModel() instanceof HumanoidModel<?> model) {
            this.body = model.body;
        } else if (context.getModel() instanceof AnimalModelAgeableListModel model) {
            this.body = model.callGetBodyParts().iterator().next();
            xRot = Mth.HALF_PI;
        } else {
            this.body = null;
            this.tanks = null;
            this.baseY = 0.0F;
            this.baseZ = 0.0F;
            this.extraXRot = 0.0F;
            return;
        }

        this.baseY = y;
        this.baseZ = z;
        this.extraXRot = xRot;

        // Each tank cube is centered at X=0, bottom-anchored at Y=0 (box Y from -8..0) and front-anchored at Z=0 (box Z from 0..4),
        // matching the exact 32x32 GC5 oxygen_tanks.png UV atlas so per-size scaling grows naturally upward & outward without UV distortion.
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition partDefinition = meshDefinition.getRoot();
        partDefinition.addOrReplaceChild(Constant.Item.SMALL_OXYGEN_TANK, CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -8.0F, 0.0F, 4, 8, 4, CubeDeformation.NONE), PartPose.ZERO);
        partDefinition.addOrReplaceChild(Constant.Item.MEDIUM_OXYGEN_TANK, CubeListBuilder.create()
                .texOffs(16, 0).addBox(-2.0F, -8.0F, 0.0F, 4, 8, 4, CubeDeformation.NONE), PartPose.ZERO);
        partDefinition.addOrReplaceChild(Constant.Item.LARGE_OXYGEN_TANK, CubeListBuilder.create()
                .texOffs(0, 16).addBox(-2.0F, -8.0F, 0.0F, 4, 8, 4, CubeDeformation.NONE), PartPose.ZERO);
        partDefinition.addOrReplaceChild(Constant.Item.INFINITE_OXYGEN_TANK, CubeListBuilder.create()
                .texOffs(16, 16).addBox(-2.0F, -8.0F, 0.0F, 4, 8, 4, CubeDeformation.NONE), PartPose.ZERO);

        this.tanks = partDefinition.bake(32, 32);
    }

    @Override
    public void render(PoseStack matrices, MultiBufferSource vertexConsumers, int light, T entity, float limbAngle, float limbDistance, float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (this.tanks == null || this.body == null) return;

        String tankSize1 = entity.galacticraft$tankSize(0);
        String tankSize2 = entity.galacticraft$tankSize(1);
        ModelPart tank1 = this.tanks.hasChild(tankSize1) ? this.tanks.getChild(tankSize1) : null;
        ModelPart tank2 = this.tanks.hasChild(tankSize2) ? this.tanks.getChild(tankSize2) : null;
        if (tank1 == null && tank2 == null) {
            return;
        }

        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        SpaceSuitTier suitTier = chest.getItem() instanceof SpaceSuitPiece piece ? piece.getSuitTier() : null;

        float extraZPx = 0.0F;
        float spreadXPx = 2.05F;
        float bottomYPx = this.baseY + 8.5F;
        if (suitTier != null) {
            if (suitTier == SpaceSuitTier.IVA_ATMOSPHERIC) {
                extraZPx = 1.0F;
            } else if (suitTier == SpaceSuitTier.EVA_HYPERBARIC_HAZARD) {
                extraZPx = 5.4F;
                spreadXPx = 2.35F;
                bottomYPx = this.baseY + 9.4F;
            } else if (suitTier.isEva()) {
                extraZPx = 4.5F;
                spreadXPx = 2.25F;
                bottomYPx = this.baseY + 9.2F;
            }
        }

        VertexConsumer vertexConsumer = vertexConsumers.getBuffer(RenderType.entityCutoutNoCull(this.getTextureLocation(entity), true));

        matrices.pushPose();
        if (entity instanceof Zombie zombie && zombie.isBaby()) {
            matrices.scale(0.75F, 0.75F, 0.75F);
            matrices.translate(0.0F, 1.0F, 0.0F);
        }

        this.body.translateAndRotate(matrices);
        if (this.extraXRot != 0.0F) {
            matrices.mulPose(com.mojang.math.Axis.XP.rotation(this.extraXRot));
        }

        float mountZ = (this.baseZ + extraZPx) / 16.0F;
        float mountY = bottomYPx / 16.0F;
        float spreadX = spreadXPx / 16.0F;

        if (tank1 != null) {
            renderScaledTank(matrices, vertexConsumer, light, tank1, tankSize1, +spreadX, mountY, mountZ);
        }
        if (tank2 != null) {
            renderScaledTank(matrices, vertexConsumer, light, tank2, tankSize2, -spreadX, mountY, mountZ);
        }

        matrices.popPose();
    }

    private static void renderScaledTank(
            PoseStack matrices,
            VertexConsumer vertexConsumer,
            int light,
            ModelPart part,
            String tankId,
            float x,
            float y,
            float z
    ) {
        float sx;
        float sy;
        float sz;
        if (Constant.Item.SMALL_OXYGEN_TANK.equals(tankId)) {
            sx = 0.72F;
            sy = 0.62F;
            sz = 0.72F;
        } else if (Constant.Item.MEDIUM_OXYGEN_TANK.equals(tankId)) {
            sx = 0.94F;
            sy = 0.94F;
            sz = 0.94F;
        } else if (Constant.Item.LARGE_OXYGEN_TANK.equals(tankId)) {
            sx = 1.15F;
            sy = 1.32F;
            sz = 1.15F;
        } else {
            // Infinite tank
            sx = 1.00F;
            sy = 1.12F;
            sz = 1.00F;
        }

        matrices.pushPose();
        matrices.translate(x, y, z);
        matrices.scale(sx, sy, sz);
        part.render(matrices, vertexConsumer, light, OverlayTexture.NO_OVERLAY);
        matrices.popPose();
    }

    @Override
    protected ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
