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
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.MachineAnimSpec;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer;
import dev.galacticraft.mod.content.block.entity.machine.AbstractSolarPanelBlockEntity;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Renders the 3x3x3 v4 NASA/SpaceX solar array wing assembly (and DC energy flow pulses)
 * above the static baked pedestal and mast, with live sun-angle tracking for the Advanced Solar Panel.
 */
@Environment(EnvType.CLIENT)
public class SolarPanelBlockEntityRenderer implements BlockEntityRenderer<AbstractSolarPanelBlockEntity> {
    public SolarPanelBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static LayerDefinition getTexturedModelData() {
        MeshDefinition meshDefinition = new MeshDefinition();
        PartDefinition partDefinition = meshDefinition.getRoot();
        partDefinition.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_POLE, CubeListBuilder.create().texOffs(94, 50).addBox(-1.5F, 0.0F, -1.5F, 3, 24, 3, CubeDeformation.NONE), PartPose.ZERO);
        PartDefinition panel = partDefinition.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL, CubeListBuilder.create().texOffs(0, 0).addBox(-23F, -1F, -23F, 46, 1, 46, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_HORIZONTAL_1, CubeListBuilder.create().texOffs(0, 48).addBox(-24F, -2F, -23F, 1, 1, 46, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_HORIZONTAL_2, CubeListBuilder.create().texOffs(0, 48).addBox(-9F, -2F, -23F, 1, 1, 46, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_HORIZONTAL_3, CubeListBuilder.create().texOffs(0, 48).addBox(8F, -2F, -23F, 1, 1, 46, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_HORIZONTAL_4, CubeListBuilder.create().texOffs(0, 48).addBox(23F, -2F, -23F, 1, 1, 46, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_VERTICAL_1, CubeListBuilder.create().texOffs(94, 48).addBox(-24F, -2F, 23F, 48, 1, 1, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_VERTICAL_2, CubeListBuilder.create().texOffs(94, 48).addBox(-24F, -2F, -24F, 48, 1, 1, CubeDeformation.NONE), PartPose.ZERO);
        panel.addOrReplaceChild(Constant.ModelPartName.SOLAR_PANEL_PANEL_VERTICAL_3, CubeListBuilder.create().texOffs(94, 48).addBox(-24F, -2F, -0.5F, 48, 1, 1, CubeDeformation.NONE), PartPose.ZERO);
        return LayerDefinition.create(meshDefinition, 256, 128);
    }

    @Override
    public void render(AbstractSolarPanelBlockEntity blockEntity, float tickDelta, PoseStack matrices, MultiBufferSource vertexConsumers, int light, int overlay) {
        BlockState state = blockEntity.getBlockState();
        String machineId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        MachineAnimSpec spec = GCMachineAnimRegistry.INSTANCE.get(machineId);
        if (spec == null) {
            return;
        }

        int upperLight = blockEntity.getLevel() != null
                ? LevelRenderer.getLightColor(blockEntity.getLevel(), blockEntity.getBlockPos().relative(Direction.UP, 2))
                : light;
        boolean active = state.hasProperty(MachineBlock.ACTIVE) && state.getValue(MachineBlock.ACTIVE);
        String machineState = active ? "active" : "idle";
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        float tSec = GCMachineAnimationRenderer.computeTimeSeconds(blockEntity.getLevel(), tickDelta);

        boolean followsSun = blockEntity.followsSun();
        float tiltDeg = -22.5F;
        if (followsSun && blockEntity.getLevel() != null && active) {
            tiltDeg = Mth.clamp((float) Math.toDegrees(blockEntity.getTilt(tickDelta)), -36.0F, 36.0F);
        }

        byte[] cellVisuals = blockEntity instanceof MachineMaintenanceHost host ? host.gc$getClientVisualCells() : null;

        matrices.pushPose();
        GCMachineAnimationRenderer.applyHorizontalFacing(matrices, facing);
        GCMachineAnimationRenderer.renderSpecCuboidsWithSolarWear(
                spec, machineState, -1, tSec, active,
                matrices, vertexConsumers, upperLight,
                tiltDeg, followsSun, cellVisuals
        );
        matrices.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(AbstractSolarPanelBlockEntity blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
