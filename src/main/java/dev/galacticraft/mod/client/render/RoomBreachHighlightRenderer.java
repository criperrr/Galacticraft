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

package dev.galacticraft.mod.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraft.mod.client.environment.ClientRoomAtmosphereState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Sodium 0.6 / Iris-safe wireframe overlay highlighting room breaches for the Leak Detector
 * and shell boundaries for {@code /galacticraft atmosphere debug}.
 */
@Environment(EnvType.CLIENT)
public final class RoomBreachHighlightRenderer {
    private RoomBreachHighlightRenderer() {
    }

    public static void render(@NotNull WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        List<BlockPos> positions = ClientRoomAtmosphereState.getActiveHighlights(mc.level.getGameTime());
        if (positions.isEmpty()) {
            return;
        }
        MultiBufferSource consumers = context.consumers();
        PoseStack poseStack = context.matrixStack();
        if (consumers == null || poseStack == null) {
            return;
        }

        Vec3 cam = context.camera().getPosition();
        VertexConsumer lineConsumer = consumers.getBuffer(RenderType.lines());
        boolean debugShell = ClientRoomAtmosphereState.isHighlightDebugShell();
        float r = debugShell ? 0.25F : 1.0F;
        float g = debugShell ? 0.85F : 0.28F;
        float b = debugShell ? 1.0F : 0.22F;
        float a = 0.92F;

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            LevelRenderer.renderLineBox(
                    poseStack,
                    lineConsumer,
                    pos.getX() - 0.01, pos.getY() - 0.01, pos.getZ() - 0.01,
                    pos.getX() + 1.01, pos.getY() + 1.01, pos.getZ() + 1.01,
                    r, g, b, a
            );
        }
        poseStack.popPose();
    }
}
