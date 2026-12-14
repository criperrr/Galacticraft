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
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry.MachineAnimSpec;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer;
import dev.galacticraft.mod.content.block.entity.machine.Helium3FusionReactorBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Renders the unified 3x3x3 v4 textured 165-cuboid Tokamak / MHD Fusion Reactor once formed,
 * including all 8 copper TF D-coils, internal PF rings, 8 tungsten divertors, NBI injectors,
 * Thomson-scattering laser, falling He-3 pellets, and 12 helical {@code tokamak_orbit} plasma filaments.
 */
@Environment(EnvType.CLIENT)
public class Helium3FusionReactorRenderer implements BlockEntityRenderer<Helium3FusionReactorBlockEntity> {
    private final BlockPos.MutableBlockPos scratchLightPos = new BlockPos.MutableBlockPos();

    public Helium3FusionReactorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(Helium3FusionReactorBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!be.isMultiblockFormed()) {
            return;
        }
        MachineAnimSpec spec = GCMachineAnimRegistry.INSTANCE.get("helium3_fusion_reactor");
        if (spec == null) {
            return;
        }

        BlockPos pos = be.getBlockPos();
        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : Direction.NORTH;
        Direction back = facing.getOpposite();
        int coreOffsetX = back.getStepX() * 2;
        int coreOffsetY = 1;
        int coreOffsetZ = back.getStepZ() * 2;
        float dx = coreOffsetX + 0.5F;
        float dy = coreOffsetY + 0.5F;
        float dz = coreOffsetZ + 0.5F;

        int coreLight = packedLight;
        if (be.getLevel() != null) {
            this.scratchLightPos.set(pos.getX() + coreOffsetX, pos.getY() + coreOffsetY + 2, pos.getZ() + coreOffsetZ);
            coreLight = LevelRenderer.getLightColor(be.getLevel(), this.scratchLightPos);
        }

        boolean active = be.getBurnTime() > 0 || be.getPlasmaTempMk() >= Helium3FusionReactorBlockEntity.IGNITION_TEMP_MK;
        String machineState = active ? "active" : "idle";
        float tSec = GCMachineAnimationRenderer.computeTimeSeconds(be.getLevel(), partialTick);

        org.joml.Quaternionf rot = switch (facing) {
            case EAST -> GCMachineAnimationRenderer.ROT_EAST;
            case SOUTH -> GCMachineAnimationRenderer.ROT_SOUTH;
            case WEST -> GCMachineAnimationRenderer.ROT_WEST;
            default -> null;
        };

        poseStack.pushPose();
        poseStack.translate(dx, dy, dz);
        if (rot != null) {
            poseStack.mulPose(rot);
        }
        GCMachineAnimationRenderer.renderSpecCuboids(
                spec, machineState, -1, tSec, active,
                poseStack, buffer, coreLight, 0.0F, false
        );
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(Helium3FusionReactorBlockEntity blockEntity) {
        return blockEntity.isMultiblockFormed();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
