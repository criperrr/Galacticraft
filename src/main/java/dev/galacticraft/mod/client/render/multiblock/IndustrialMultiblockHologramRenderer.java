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
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * World-space 3D layer-by-layer hologram projection for Immersive-Engineering-style industrial multiblocks,
 * triggered from the Aerospace Manual DataPad.
 *
 * <p>In Creative mode, {@code Shift+Click} with the {@code StandardWrench} on or near the anchored
 * hologram sends {@link InstantBuildMultiblockPayload} to construct and form the machine immediately.
 */
@Environment(EnvType.CLIENT)
public final class IndustrialMultiblockHologramRenderer {
    private static final float MISSING_MINI_SCALE = 0.42F;
    private static final double MISSING_MINI_OFFSET = (1.0 - MISSING_MINI_SCALE) * 0.5;
    private static final float GHOST_ALPHA = 0.58F;

    private static @Nullable ResourceLocation activeBlueprintId = null;
    private static @Nullable BlockPos anchorMasterPos = null;
    private static Direction anchorFacing = Direction.NORTH;
    private static int visibleMaxLayer = -1; // -1 = all layers

    private static final List<PendingCell> MISSING_CELLS = new ArrayList<>(32);
    private static final List<BlockPos> WRONG_CELLS = new ArrayList<>(16);
    private static final GhostVertexConsumer GHOST_CONSUMER = new GhostVertexConsumer();

    private record PendingCell(int x, int y, int z, BlockState expectedState, boolean isCore) {
    }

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
     * Starts or re-anchors projecting {@code blueprintId} in front of the player.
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
        anchorMasterPos = bp.computeGroundedMasterPos(mc.player.blockPosition().relative(lookDir, 3));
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
        anchorMasterPos = bp.computeAnchoredMasterPos(ctx.getClickedPos(), ctx.getClickedFace());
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

        double camX = cam.x;
        double camY = cam.y;
        double camZ = cam.z;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();

        MISSING_CELLS.clear();
        WRONG_CELLS.clear();

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;

        List<IndustrialMultiblockBlueprint.CellRequirement> cells = bp.cells();
        for (int i = 0; i < cells.size(); i++) {
            IndustrialMultiblockBlueprint.CellRequirement cell = cells.get(i);
            BlockPos worldPos = bp.toWorldPos(anchorMasterPos, anchorFacing, cell.localX(), cell.localY(), cell.localZ());
            minX = Math.min(minX, worldPos.getX());
            minY = Math.min(minY, worldPos.getY());
            minZ = Math.min(minZ, worldPos.getZ());
            maxX = Math.max(maxX, worldPos.getX());
            maxY = Math.max(maxY, worldPos.getY());
            maxZ = Math.max(maxZ, worldPos.getZ());

            if (visibleMaxLayer >= 0 && cell.localY() > visibleMaxLayer) {
                continue;
            }
            if (!level.isLoaded(worldPos)) {
                continue;
            }
            BlockState actual = level.getBlockState(worldPos);
            if (cell.matches(actual.getBlock(), bp.category(), difficulty)) {
                // Matching blocks disappear cleanly from the hologram guide (same pattern as PlatformHologramRenderer)
                continue;
            }
            if (actual.isAir() || actual.canBeReplaced()) {
                Block expectedBlock = cell.displayBlock(bp.category(), difficulty);
                BlockState expectedState = expectedBlock.defaultBlockState();
                if (expectedState.hasProperty(dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock.FACING)) {
                    expectedState = expectedState.setValue(
                            dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialCoreBlock.FACING,
                            anchorFacing
                    );
                }
                MISSING_CELLS.add(new PendingCell(
                        worldPos.getX(), worldPos.getY(), worldPos.getZ(),
                        expectedState,
                        cell.kind() == IndustrialMultiblockBlueprint.CellKind.CORE
                ));
            } else {
                WRONG_CELLS.add(worldPos.immutable());
            }
        }

        boolean renderedAny = false;

        // Sub-pass 1: Translucent ghost mini-blocks centered inside each missing world cell
        // (Replicates PlatformHologramRenderer's direct BakedModel rendering + translucent alpha wrapper;
        // never calls renderSingleBlock inside AFTER_TRANSLUCENT so vertices never drift or render opaque.)
        if (!MISSING_CELLS.isEmpty()) {
            VertexConsumer rawBlockBuf = consumers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
            GHOST_CONSUMER.bind(rawBlockBuf, GHOST_ALPHA);
            try {
                for (int i = 0; i < MISSING_CELLS.size(); i++) {
                    PendingCell cell = MISSING_CELLS.get(i);
                    poseStack.pushPose();
                    poseStack.translate(
                            (double) cell.x - camX + MISSING_MINI_OFFSET,
                            (double) cell.y - camY + MISSING_MINI_OFFSET,
                            (double) cell.z - camZ + MISSING_MINI_OFFSET
                    );
                    poseStack.scale(MISSING_MINI_SCALE, MISSING_MINI_SCALE, MISSING_MINI_SCALE);
                    BakedModel bakedModel = dispatcher.getBlockModel(cell.expectedState);
                    float r = cell.isCore ? 1.0F : 0.86F;
                    float g = cell.isCore ? 0.94F : 0.96F;
                    float b = cell.isCore ? 0.72F : 1.0F;
                    dispatcher.getModelRenderer().renderModel(
                            poseStack.last(),
                            GHOST_CONSUMER,
                            cell.expectedState,
                            bakedModel,
                            r, g, b,
                            LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY
                    );
                    poseStack.popPose();
                }
            } finally {
                GHOST_CONSUMER.unbind();
            }
            renderedAny = true;
        }

        // Sub-pass 2: Clean footprint perimeter, 3D volume envelope, centered missing guides, and pulsing red wrong boxes
        if (minX <= maxX) {
            VertexConsumer lineBuf = consumers.getBuffer(RenderType.lines());
            double envMinX = minX - camX;
            double envMinY = minY - camY;
            double envMinZ = minZ - camZ;
            double envMaxX = maxX + 1.0 - camX;
            double envMaxY = maxY + 1.0 - camY;
            double envMaxZ = maxZ + 1.0 - camZ;

            // Ground footprint perimeter (bright amber-gold)
            LevelRenderer.renderLineBox(
                    poseStack, lineBuf,
                    envMinX - 0.01, envMinY + 0.01, envMinZ - 0.01,
                    envMaxX + 0.01, envMinY + 0.08, envMaxZ + 0.01,
                    1.0F, 0.78F, 0.18F, 0.80F
            );
            // Full 3D occupied volume outer wireframe (soft cyan-amber envelope)
            LevelRenderer.renderLineBox(
                    poseStack, lineBuf,
                    envMinX - 0.01, envMinY + 0.01, envMinZ - 0.01,
                    envMaxX + 0.01, envMaxY, envMaxZ + 0.01,
                    0.22F, 0.80F, 0.95F, 0.32F
            );

            for (int i = 0; i < MISSING_CELLS.size(); i++) {
                PendingCell cell = MISSING_CELLS.get(i);
                double pad = cell.isCore ? 0.24 : 0.27;
                double hi = 1.0 - pad;
                LevelRenderer.renderLineBox(
                        poseStack, lineBuf,
                        (double) cell.x - camX + pad,
                        (double) cell.y - camY + pad,
                        (double) cell.z - camZ + pad,
                        (double) cell.x - camX + hi,
                        (double) cell.y - camY + hi,
                        (double) cell.z - camZ + hi,
                        cell.isCore ? 0.98F : 0.16F,
                        cell.isCore ? 0.76F : 0.86F,
                        cell.isCore ? 0.18F : 1.0F,
                        0.78F
                );
            }

            if (!WRONG_CELLS.isEmpty()) {
                float partialTick = context.tickCounter().getGameTimeDeltaPartialTick(false);
                float pulse = 0.65F + 0.35F * Mth.sin(((float) (level.getGameTime() % 24000L) + partialTick) * 0.25F);
                float redAlpha = 0.55F + 0.35F * pulse;
                for (int i = 0; i < WRONG_CELLS.size(); i++) {
                    BlockPos wp = WRONG_CELLS.get(i);
                    LevelRenderer.renderLineBox(
                            poseStack, lineBuf,
                            (double) wp.getX() - camX - 0.002,
                            (double) wp.getY() - camY - 0.002,
                            (double) wp.getZ() - camZ - 0.002,
                            (double) wp.getX() - camX + 1.002,
                            (double) wp.getY() - camY + 1.002,
                            (double) wp.getZ() - camZ + 1.002,
                            1.0F, 0.18F, 0.18F, redAlpha
                    );
                }
            }
            renderedAny = true;
        }

        // Sub-pass 3: Flush hologram batches cleanly inside AFTER_TRANSLUCENT (Sodium / Iris / ImmediatelyFast safe)
        if (renderedAny && consumers instanceof MultiBufferSource.BufferSource bufferSource) {
            bufferSource.endBatch(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
            bufferSource.endBatch(RenderType.lines());
        }
    }

    /**
     * Reusable zero-allocation {@link VertexConsumer} wrapper that attenuates vertex alpha so
     * {@link net.minecraft.client.renderer.block.ModelBlockRenderer#renderModel} renders crisp translucent holograms.
     */
    private static final class GhostVertexConsumer implements VertexConsumer {
        private VertexConsumer delegate;
        private float alphaScale = 1.0F;
        private int alphaScale255 = 255;

        void bind(@NotNull VertexConsumer delegate, float alphaScale) {
            this.delegate = delegate;
            this.alphaScale = Mth.clamp(alphaScale, 0.0F, 1.0F);
            this.alphaScale255 = Math.round(this.alphaScale * 255.0F);
        }

        void unbind() {
            this.delegate = null;
        }

        @Override
        public @NotNull VertexConsumer addVertex(float x, float y, float z) {
            this.delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setColor(int r, int g, int b, int a) {
            this.delegate.setColor(r, g, b, (a * this.alphaScale255) / 255);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setUv(float u, float v) {
            this.delegate.setUv(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setUv1(int u, int v) {
            this.delegate.setUv1(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setUv2(int u, int v) {
            this.delegate.setUv2(u, v);
            return this;
        }

        @Override
        public @NotNull VertexConsumer setNormal(float nx, float ny, float nz) {
            this.delegate.setNormal(nx, ny, nz);
            return this;
        }

        @Override
        public void addVertex(
                float x, float y, float z,
                int color,
                float u, float v,
                int overlay, int light,
                float nx, float ny, float nz
        ) {
            int a = (((color >>> 24) & 0xFF) * this.alphaScale255) / 255;
            int ghostColor = (a << 24) | (color & 0x00FFFFFF);
            this.delegate.addVertex(x, y, z, ghostColor, u, v, overlay, light, nx, ny, nz);
        }

        @Override
        public void putBulkData(
                @NotNull PoseStack.Pose pose,
                @NotNull BakedQuad quad,
                float r, float g, float b, float a,
                int light, int overlay
        ) {
            this.delegate.putBulkData(pose, quad, r, g, b, a * this.alphaScale, light, overlay);
        }

        @Override
        public void putBulkData(
                @NotNull PoseStack.Pose pose,
                @NotNull BakedQuad quad,
                float[] brightness,
                float r, float g, float b, float a,
                int[] lights, int overlay,
                boolean mulColor
        ) {
            this.delegate.putBulkData(pose, quad, brightness, r, g, b, a * this.alphaScale, lights, overlay, mulColor);
        }
    }
}
