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
import dev.galacticraft.mod.client.render.platform.PlatformModelLoader;
import dev.galacticraft.mod.client.render.platform.PlatformRuntimeModel;
import dev.galacticraft.mod.client.render.platform.PlatformRuntimeModelRenderer;
import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Renders the real 3D {@code landing_pad_3x3} / {@code 5x5} / {@code 7x7} runtime model (drainage
 * grates, sunken blast deflector, 3D corner beacon bollards, animated guidance vanes, and
 * full-bright {@code emissive_quads}) plus the 4 color-coded lateral perimeter I/O ports when a
 * {@link LandingPadTerminalBlockEntity} is formed.
 */
@Environment(EnvType.CLIENT)
public class LandingPadTerminalBlockEntityRenderer implements BlockEntityRenderer<LandingPadTerminalBlockEntity> {
    private static final int VIEW_DISTANCE = 256;

    private final PlatformRuntimeModelRenderer modelRenderer = new PlatformRuntimeModelRenderer();

    public LandingPadTerminalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(LandingPadTerminalBlockEntity blockEntity) {
        return blockEntity.isPadFormed();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void render(
            LandingPadTerminalBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer.renderBlockEntityAnimatedParts(
                blockEntity, partialTick, poseStack, bufferSource, packedLight
        );
        if (!blockEntity.isPadFormed()) {
            return;
        }

        PlatformRuntimeModel model = PlatformModelLoader.INSTANCE.getModel(blockEntity.getRuntimeModelKey());
        if (model == null) {
            return;
        }

        Level level = blockEntity.getLevel();
        BlockPos terminalPos = blockEntity.getBlockPos();
        BlockPos padCenter = blockEntity.getPadCenterPos();

        int light = this.modelRenderer.samplePlatformDeckLight(level, padCenter, packedLight);

        double seconds = level != null
                ? ((double) level.getGameTime() + (double) partialTick) / 20.0
                : 0.0;

        int offsetX = padCenter.getX() - terminalPos.getX();
        int offsetY = padCenter.getY() - terminalPos.getY();
        int offsetZ = padCenter.getZ() - terminalPos.getZ();

        poseStack.pushPose();
        poseStack.translate(offsetX + 0.5F, offsetY, offsetZ + 0.5F);

        float yRotDeg = PlatformRuntimeModelRenderer.facingToYRotDegrees(blockEntity.getPadFacing());
        if (yRotDeg != 0.0F) {
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotDeg));
        }

        float xzScale = blockEntity.getRuntimeModelXzScale();
        poseStack.pushPose();
        if (xzScale != 1.0F) {
            poseStack.scale(xzScale, 1.0F, xzScale);
        }
        boolean padLit = dev.galacticraft.mod.content.block.platform.PlatformLightingZone.DECK
                .isEnabledIn(blockEntity.getEffectiveLightingZoneMask());
        this.modelRenderer.setFloodLightState(padLit, padLit);
        try {
            this.modelRenderer.renderRuntimeModel(model, seconds, poseStack, bufferSource, light, null);
            this.modelRenderer.renderIntegratedUpgrades(
                    blockEntity.getRuntimeModelKey(),
                    blockEntity.getUpgradeSlotCount(),
                    blockEntity::getUpgradeSlot,
                    level,
                    padCenter,
                    blockEntity.getPadFacing(),
                    seconds,
                    partialTick,
                    poseStack,
                    bufferSource,
                    light
            );
        } finally {
            this.modelRenderer.setFloodLightState(true, true);
        }
        poseStack.popPose();

        this.modelRenderer.renderPerimeterIoPorts(blockEntity.getIoPorts(), poseStack, bufferSource);
        poseStack.popPose();
    }
}
