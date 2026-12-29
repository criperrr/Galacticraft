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

package dev.galacticraft.mod.client.render.multiblock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.client.difficulty.ClientDifficultyState;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry;
import dev.galacticraft.mod.network.c2s.InstantBuildMultiblockPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * World-space 3D layer-by-layer hologram projection for Immersive-Engineering-style industrial multiblocks,
 * triggered from the Aerospace Manual DataPad.
 *
 * <p>In Creative mode, {@code Shift+Click} with the {@code StandardWrench} on or near the anchored
 * hologram sends {@link InstantBuildMultiblockPayload} to construct and form the machine immediately.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialMultiblockHologramRenderer {
    private static @Nullable ResourceLocation activeBlueprintId = null;
    private static @Nullable BlockPos anchorMasterPos = null;
    private static Direction anchorFacing = Direction.NORTH;
    private static int visibleMaxLayer = -1; // -1 = all layers

    private IndustrialMultiblockHologramRenderer() {
    }

    public static void clear() {
        activeBlueprintId = null;
        anchorMasterPos = null;
        visibleMaxLayer = -1;
    }

    public static boolean hasActiveProjection() {
        return activeBlueprintId != null;
    }

    /**
     * Starts projecting {@code blueprintId} in front of the player (or clears if the same blueprint is re-clicked).
     */
    public static void projectFromManual(@NotNull ResourceLocation blueprintId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(blueprintId);
        if (bp == null) {
            return;
        }
        activeBlueprintId = blueprintId;
        Direction lookDir = mc.player.getDirection();
        anchorFacing = lookDir.getOpposite();
        anchorMasterPos = mc.player.blockPosition().relative(lookDir, 3);
        visibleMaxLayer = -1;
        mc.player.displayClientMessage(
                Component.translatable("message.galacticraft.hologram.projected", Component.translatable(bp.nameKey())),
                true
        );
    }

    /**
     * Handles DataPad right-click in world: re-anchors active hologram or steps layers when sneaking.
     */
    public static boolean handleDataPadUseOn(@NotNull UseOnContext ctx) {
        if (activeBlueprintId == null || ctx.getPlayer() == null) {
            return false;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(activeBlueprintId);
        if (bp == null) {
            clear();
            return false;
        }
        if (ctx.getPlayer().isShiftKeyDown()) {
            // Cycle layer filter: all (-1) -> 0 -> 1 -> ... -> clear
            if (visibleMaxLayer < 0) {
                visibleMaxLayer = 0;
            } else if (visibleMaxLayer + 1 < bp.sizeY()) {
                visibleMaxLayer++;
            } else {
                clear();
                ctx.getPlayer().displayClientMessage(Component.translatable("message.galacticraft.hologram.cleared"), true);
                return true;
            }
            ctx.getPlayer().displayClientMessage(
                    Component.translatable("message.galacticraft.hologram.layer", visibleMaxLayer + 1, bp.sizeY()),
                    true
            );
            return true;
        }
        anchorMasterPos = ctx.getClickedPos().relative(ctx.getClickedFace());
        anchorFacing = ctx.getHorizontalDirection().getOpposite();
        ctx.getPlayer().displayClientMessage(
                Component.translatable("message.galacticraft.hologram.anchored", anchorMasterPos.toShortString()),
                true
        );
        return true;
    }

    /**
     * Handles Creative {@code Shift+Click} with {@code StandardWrench} on an active hologram.
     */
    public static boolean handleWrenchUseOn(@NotNull UseOnContext ctx) {
        if (activeBlueprintId == null || anchorMasterPos == null || ctx.getPlayer() == null) {
            return false;
        }
        if (!ctx.getPlayer().isCreative() || !ctx.getPlayer().isShiftKeyDown()) {
            return false;
        }
        if (ctx.getClickedPos().distSqr(anchorMasterPos) > 10.0 * 10.0) {
            return false;
        }
        ClientPlayNetworking.send(new InstantBuildMultiblockPayload(activeBlueprintId, anchorMasterPos, anchorFacing));
        clear();
        return true;
    }

    public static void render(@NotNull WorldRenderContext context) {
        if (activeBlueprintId == null || anchorMasterPos == null) {
            return;
        }
        Level level = context.world();
        PoseStack poseStack = context.matrixStack();
        MultiBufferSource consumers = context.consumers();
        if (level == null || poseStack == null || consumers == null) {
            return;
        }
        IndustrialMultiblockBlueprint bp = IndustrialMultiblockRegistry.get(activeBlueprintId);
        if (bp == null) {
            clear();
            return;
        }

        Vec3 cam = context.camera().getPosition();
        if (cam.distanceToSqr(anchorMasterPos.getX() + 0.5, anchorMasterPos.getY() + 0.5, anchorMasterPos.getZ() + 0.5) > 64.0 * 64.0) {
            return;
        }

        GCModDifficulty difficulty = ClientDifficultyState.getCurrentDifficulty();
        // Auto-clear immediately once the multiblock has formed at anchorMasterPos
        if (level.getBlockEntity(anchorMasterPos) instanceof dev.galacticraft.api.multiblock.MultiVoxelMaster) {
            clear();
            return;
        }
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();

        for (IndustrialMultiblockBlueprint.CellRequirement cell : bp.cells()) {
            if (visibleMaxLayer >= 0 && cell.localY() > visibleMaxLayer) {
                continue;
            }
            BlockPos worldPos = bp.toWorldPos(anchorMasterPos, anchorFacing, cell.localX(), cell.localY(), cell.localZ());
            BlockState actual = level.getBlockState(worldPos);
            boolean matched = cell.matches(actual.getBlock(), bp.category(), difficulty);

            double rx = worldPos.getX() - cam.x;
            double ry = worldPos.getY() - cam.y;
            double rz = worldPos.getZ() - cam.z;

            if (matched) {
                VertexConsumer lineConsumer = consumers.getBuffer(RenderType.lines());
                LevelRenderer.renderLineBox(poseStack, lineConsumer,
                        rx + 0.02, ry + 0.02, rz + 0.02,
                        rx + 0.98, ry + 0.98, rz + 0.98,
                        0.22F, 0.85F, 0.45F, 0.55F);
            } else if (!actual.isAir()) {
                VertexConsumer lineConsumer = consumers.getBuffer(RenderType.lines());
                LevelRenderer.renderLineBox(poseStack, lineConsumer,
                        rx + 0.01, ry + 0.01, rz + 0.01,
                        rx + 0.99, ry + 0.99, rz + 0.99,
                        0.95F, 0.25F, 0.25F, 0.95F);
            } else {
                // Render scaled ghost mini-block inside the missing cell
                Block expectedBlock = cell.displayBlock(bp.category(), difficulty);
                BlockState expectedState = expectedBlock.defaultBlockState();
                poseStack.pushPose();
                poseStack.translate(rx + 0.175, ry + 0.175, rz + 0.175);
                poseStack.scale(0.65F, 0.65F, 0.65F);
                dispatcher.renderSingleBlock(expectedState, poseStack, consumers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                poseStack.popPose();

                // Re-acquire RenderType.lines() AFTER renderSingleBlock (Fabulous graphics flushes shared buffers!)
                VertexConsumer lineConsumer = consumers.getBuffer(RenderType.lines());
                boolean isCore = cell.kind() == IndustrialMultiblockBlueprint.CellKind.CORE;
                LevelRenderer.renderLineBox(poseStack, lineConsumer,
                        rx + 0.04, ry + 0.04, rz + 0.04,
                        rx + 0.96, ry + 0.96, rz + 0.96,
                        isCore ? 0.95F : 0.18F,
                        isCore ? 0.72F : 0.78F,
                        isCore ? 0.15F : 0.95F,
                        0.85F);
            }
        }
    }
}
