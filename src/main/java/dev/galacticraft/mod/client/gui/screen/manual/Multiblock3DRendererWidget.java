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

package dev.galacticraft.mod.client.gui.screen.manual;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.api.block.WireBlock;
import dev.galacticraft.mod.client.gui.theme.GCGuiAnimator;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimRegistry;
import dev.galacticraft.mod.client.render.block.entity.machine.GCMachineAnimationRenderer;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.machine.AbstractIndustrialMultiblockBlock;
import dev.galacticraft.mod.content.block.machine.IndustrialArcFurnaceBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.block.special.launchpad.AbstractLaunchPad;
import dev.galacticraft.mod.manual.ManualPage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ponder-style interactive 3D isometric multiblock preview widget for the Aerospace Workshop.
 *
 * <p>Resolves true in-world block states (3x3 launch pad {@code PART} tiles, {@code CryogenicChamberPart.TOP},
 * horizontal machine facings, active LEDs), renders animated {@link GCMachineAnimRegistry} sub-models
 * (including the full 3x3 solar panel array mast &amp; wings), connects adjacent {@link WireBlock} cables,
 * and supports drag rotation, auto-spin toggle, layer stepping, and Sodium/Iris-safe batching.
 */
@Environment(EnvType.CLIENT)
public final class Multiblock3DRendererWidget {
    private static final ResourceLocation WIRE_SURFACE_TEX = Constant.id("textures/item/aerospace_tablet_surface.png");
    private static final int STAGE_HEIGHT = 104;

    private final ManualPage.Multiblock3DPage page;
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<ResourceLocation, Integer> blockCounts = new LinkedHashMap<>();
    private final @Nullable BlockState formedModelState;
    private final float formedOffsetX;
    private final float formedOffsetY;
    private final float formedOffsetZ;
    private final int sizeY;
    private final float boundsMinX, boundsMaxX;
    private final float boundsMinY, boundsMaxY;
    private final float boundsMinZ, boundsMaxZ;

    private float yawDeg = 32.0F;
    private float pitchDeg = 26.0F;
    private boolean autoSpin = true;
    private boolean showFormedModel;
    private int maxVisibleLayer;
    private boolean dragging = false;

    private int lastX;
    private int lastY;
    private int lastW;
    private int lastH;

    public Multiblock3DRendererWidget(@NotNull ManualPage.Multiblock3DPage page) {
        this.page = page;
        Map<BlockPos, Block> rawBlocks = new LinkedHashMap<>();
        int layers = page.layers().size();
        for (int y = 0; y < layers; y++) {
            List<String> rows = page.layers().get(y);
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z);
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (key.isBlank()) {
                        continue;
                    }
                    ResourceLocation blockId = page.palette().get(key);
                    if (blockId == null) {
                        continue;
                    }
                    Block block = BuiltInRegistries.BLOCK.get(blockId);
                    if (block != Blocks.AIR) {
                        BlockPos pos = new BlockPos(x, y, z);
                        rawBlocks.put(pos, block);
                        // Only include player-craftable/placeable blocks in the build material list
                        if (block.asItem() != Items.AIR) {
                            this.blockCounts.merge(blockId, 1, Integer::sum);
                        }
                    }
                }
            }
        }

        // Resolve true connected BlockStates (3x3 launch pad parts, cryo top/mid, machine facing/active)
        float minX = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY, maxZ = Float.NEGATIVE_INFINITY;

        for (Map.Entry<BlockPos, Block> e : rawBlocks.entrySet()) {
            BlockPos pos = e.getKey();
            Block block = e.getValue();
            BlockState state = resolveDisplayState(pos, block, rawBlocks);
            this.blocks.put(pos, state);

            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX() + 1.0F);
            minY = Math.min(minY, pos.getY());
            maxY = Math.max(maxY, pos.getY() + 1.0F);
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ() + 1.0F);

            // Expand virtual bounding box for 3x3x3 BER solar panel mast + wings so it frames cleanly!
            if (block == GCBlocks.BASIC_SOLAR_PANEL || block == GCBlocks.ADVANCED_SOLAR_PANEL) {
                minX = Math.min(minX, pos.getX() - 1.0F);
                maxX = Math.max(maxX, pos.getX() + 2.0F);
                maxY = Math.max(maxY, pos.getY() + 2.6F);
                minZ = Math.min(minZ, pos.getZ() - 1.0F);
                maxZ = Math.max(maxZ, pos.getZ() + 2.0F);
            }
        }

        if (!Float.isFinite(minX)) {
            minX = 0; maxX = 1; minY = 0; maxY = 1; minZ = 0; maxZ = 1;
        }
        this.boundsMinX = minX;
        this.boundsMaxX = maxX;
        this.boundsMinY = minY;
        this.boundsMaxY = maxY;
        this.boundsMinZ = minZ;
        this.boundsMaxZ = maxZ;
        this.sizeY = Math.max(1, layers);
        this.maxVisibleLayer = this.sizeY - 1;
        this.formedModelState = resolveFormedMachineState(page);
        float fx = -0.5F;
        float fy = -1.0F;
        float fz = 0.0F;
        if (this.formedModelState != null && page.blueprintId().isPresent()) {
            var bp = dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockRegistry.get(page.blueprintId().get());
            if (bp != null) {
                // Formed model faces SOUTH (180 deg around block center (0.5, y, 0.5))
                float mx = bp.masterLocalPos().getX() + 1.0F - bp.sizeX() * 0.5F;
                float my = bp.sizeY() * 0.5F - bp.masterLocalPos().getY();
                float mz = bp.masterLocalPos().getZ() + 1.0F - bp.sizeZ() * 0.5F;
                fx = -mx;
                fy = -my;
                fz = -mz;
            }
        }
        this.formedOffsetX = fx;
        this.formedOffsetY = fy;
        this.formedOffsetZ = fz;
        this.showFormedModel = this.formedModelState != null;
    }

    private static @Nullable BlockState resolveFormedMachineState(@NotNull ManualPage.Multiblock3DPage page) {
        if (page.blueprintId().isEmpty()) {
            return null;
        }
        Block block = BuiltInRegistries.BLOCK.get(page.blueprintId().get());
        if (block == Blocks.AIR || !(block instanceof AbstractIndustrialMultiblockBlock || block instanceof IndustrialArcFurnaceBlock)) {
            return null;
        }
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        }
        if (state.hasProperty(AbstractIndustrialMultiblockBlock.ASSEMBLING)) {
            state = state.setValue(AbstractIndustrialMultiblockBlock.ASSEMBLING, false);
        }
        if (state.hasProperty(IndustrialArcFurnaceBlock.ASSEMBLING)) {
            state = state.setValue(IndustrialArcFurnaceBlock.ASSEMBLING, false);
        }
        if (state.hasProperty(MachineBlock.ACTIVE)) {
            state = state.setValue(MachineBlock.ACTIVE, true);
        }
        return state;
    }

    private static BlockState resolveDisplayState(BlockPos pos, Block block, Map<BlockPos, Block> rawBlocks) {
        BlockState state = block.defaultBlockState();

        // 1. 3x3 Rocket Launch Pad connected PART states
        if (block instanceof AbstractLaunchPad) {
            boolean n = rawBlocks.get(pos.north()) instanceof AbstractLaunchPad;
            boolean s = rawBlocks.get(pos.south()) instanceof AbstractLaunchPad;
            boolean w = rawBlocks.get(pos.west()) instanceof AbstractLaunchPad;
            boolean e = rawBlocks.get(pos.east()) instanceof AbstractLaunchPad;
            AbstractLaunchPad.Part part;
            if (n && s && w && e) {
                part = AbstractLaunchPad.Part.CENTER;
            } else if (!n && s && !w && e) {
                part = AbstractLaunchPad.Part.NORTH_WEST;
            } else if (!n && s && w && !e) {
                part = AbstractLaunchPad.Part.NORTH_EAST;
            } else if (n && !s && !w && e) {
                part = AbstractLaunchPad.Part.SOUTH_WEST;
            } else if (n && !s && w && !e) {
                part = AbstractLaunchPad.Part.SOUTH_EAST;
            } else if (!n && s) {
                part = AbstractLaunchPad.Part.NORTH;
            } else if (n && !s) {
                part = AbstractLaunchPad.Part.SOUTH;
            } else if (!w && e) {
                part = AbstractLaunchPad.Part.WEST;
            } else if (w && !e) {
                part = AbstractLaunchPad.Part.EAST;
            } else {
                part = AbstractLaunchPad.Part.NONE;
            }
            return state.setValue(AbstractLaunchPad.PART, part);
        }

        // 2. Cryogenic Chamber vertical stack (middle vs top cap, facing viewer)
        if (block instanceof CryogenicChamberPart) {
            boolean hasAbove = rawBlocks.get(pos.above()) instanceof CryogenicChamberPart;
            state = state.setValue(CryogenicChamberPart.TOP, !hasAbove);
            if (state.hasProperty(CryogenicChamberBlock.FACING)) {
                state = state.setValue(CryogenicChamberBlock.FACING, Direction.SOUTH);
            }
            return state;
        }
        if (state.hasProperty(CryogenicChamberBlock.FACING)) {
            state = state.setValue(CryogenicChamberBlock.FACING, Direction.SOUTH);
        }

        // 3. Orient machines facing viewer (+Z South) and show active displays/LEDs
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        }
        if (state.hasProperty(MachineBlock.ACTIVE)) {
            state = state.setValue(MachineBlock.ACTIVE, true);
        }
        return state;
    }

    public int preferredHeight() {
        int legendRows = Math.max(1, (this.blockCounts.size() + 1) / 2);
        int toggleExtra = this.formedModelState != null ? 17 : 0;
        int extra = this.page.blueprintId().isPresent() ? 20 : 0;
        return 146 + legendRows * 16 + toggleExtra + extra;
    }

    public @NotNull List<ResourceLocation> materialBlockIds() {
        return new ArrayList<>(this.blockCounts.keySet());
    }

    public @NotNull List<String> materialSummaryLines() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> e : this.blockCounts.entrySet()) {
            Block b = BuiltInRegistries.BLOCK.get(e.getKey());
            lines.add(e.getValue() + "x " + b.getName().getString());
        }
        return lines;
    }

    public void render(@NotNull GuiGraphics graphics, @NotNull Font font, int x, int y, int w, int mouseX, int mouseY) {
        int h = preferredHeight();
        this.lastX = x;
        this.lastY = y;
        this.lastW = w;
        this.lastH = h;

        graphics.fill(x, y, x + w, y + h, 0xCC0D1829);
        graphics.fill(x, y, x + w, y + 1, 0xFF10B981);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF1E3A5F);

        Component title = Component.translatable(this.page.titleKey());
        GCGuiTheme.drawScaledText(graphics, font, title, x + 6, y + 5, 0xFF34D399, 0.78F, 0, Math.max(40, w - 116));

        // Top-right 3D controls: Auto-Spin toggle + Layer controls (when >1 layer & Blocks mode) or Reset
        int btnY = y + 3;
        drawMiniButton(graphics, font, x + w - 102, btnY, 18, 12, this.autoSpin ? "||" : ">", mouseX, mouseY);
        if (this.sizeY > 1 && !this.showFormedModel) {
            drawMiniButton(graphics, font, x + w - 82, btnY, 18, 12, "-", mouseX, mouseY);
            drawMiniButton(graphics, font, x + w - 62, btnY, 18, 12, "+", mouseX, mouseY);
            drawMiniButton(graphics, font, x + w - 42, btnY, 36, 12,
                    this.maxVisibleLayer >= this.sizeY - 1 ? "ALL" : ("Y:" + (this.maxVisibleLayer + 1) + "/" + this.sizeY),
                    mouseX, mouseY);
        } else {
            drawMiniButton(graphics, font, x + w - 82, btnY, 76, 12, "Reset 3D", mouseX, mouseY);
        }

        // Segmented toggle bar: Formed 3D Design <-> Construction Blocks (for formed industrial multiblocks)
        int stageY = y + 19;
        if (this.formedModelState != null) {
            int toggleY = y + 18;
            int totalToggleW = w - 12;
            int leftW = (totalToggleW - 2) / 2;
            int rightW = totalToggleW - 2 - leftW;
            String label3d = Component.translatable("manual.galacticraft.multiblock.mode_3d").getString();
            String labelBlocks = Component.translatable("manual.galacticraft.multiblock.mode_blocks").getString();
            drawToggleTab(graphics, font, x + 6, toggleY, leftW, 14, label3d, this.showFormedModel, mouseX, mouseY);
            drawToggleTab(graphics, font, x + 6 + leftW + 2, toggleY, rightW, 14, labelBlocks, !this.showFormedModel, mouseX, mouseY);
            stageY = y + 35;
        }

        // 3D viewport stage
        int stageX = x + 6;
        int stageW = w - 12;
        int stageH = STAGE_HEIGHT;
        graphics.fillGradient(stageX, stageY, stageX + stageW, stageY + stageH, 0xCC060C18, 0xCC0A1628);
        graphics.renderOutline(stageX, stageY, stageW, stageH, 0xFF1D4E5E);

        float spanX = Math.max(1.0F, this.boundsMaxX - this.boundsMinX);
        float spanY = Math.max(1.0F, this.boundsMaxY - this.boundsMinY);
        float spanZ = Math.max(1.0F, this.boundsMaxZ - this.boundsMinZ);
        float diag = (float) Math.sqrt(spanX * spanX + spanY * spanY + spanZ * spanZ);
        float fitPixels = Math.min(stageW * 0.64F, stageH * 0.74F);
        float scale = Mth.clamp(fitPixels / Math.max(1.6F, diag), 10.0F, 28.0F);

        renderMultiblock3D(graphics, stageX + stageW / 2, stageY + stageH / 2 + 4, scale);

        String dragHintKey = this.showFormedModel
                ? "manual.galacticraft.multiblock.drag_hint_3d"
                : "manual.galacticraft.multiblock.drag_hint";
        String dragHint = Component.translatable(dragHintKey).getString();
        GCGuiTheme.drawScaledText(graphics, font, Component.literal(dragHint), stageX + 4, stageY + stageH - 9, 0xFF64748B, 0.64F, 0, stageW - 8);

        // Caption
        int cursorY = stageY + stageH + 4;
        if (!this.page.captionKey().isEmpty()) {
            String cap = Component.translatable(this.page.captionKey()).getString();
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(cap), x + 6, cursorY, 0xFFCBD5E1, 0.70F, 0, w - 12);
            cursorY += 12;
        }

        // Material legend (2 columns, craftable/placeable blocks only)
        int colW = Math.max(40, (w - 14) / 2);
        int idx = 0;
        for (Map.Entry<ResourceLocation, Integer> e : this.blockCounts.entrySet()) {
            Block block = BuiltInRegistries.BLOCK.get(e.getKey());
            ItemStack icon = new ItemStack(block.asItem());
            int col = idx % 2;
            int row = idx / 2;
            int lx = x + 6 + col * colW;
            int ly = cursorY + row * 15;
            if (!icon.isEmpty()) {
                graphics.pose().pushPose();
                graphics.pose().translate(lx, ly, 0);
                graphics.pose().scale(0.75F, 0.75F, 1.0F);
                graphics.renderFakeItem(icon, 0, 0);
                graphics.pose().popPose();
            }
            String label = e.getValue() + "x " + block.getName().getString();
            GCGuiTheme.drawScaledText(graphics, font, Component.literal(label), lx + 15, ly + 3, 0xFFE2E8F0, 0.70F, 0, colW - 18);
            idx++;
        }

        if (this.page.blueprintId().isPresent()) {
            int pBtnX = x + 6;
            int pBtnY = y + h - 18;
            int pBtnW = w - 12;
            String btnLabel = Component.translatable("manual.galacticraft.multiblock.project_hologram").getString();
            drawMiniButton(graphics, font, pBtnX, pBtnY, pBtnW, 14, btnLabel, mouseX, mouseY);
        }
    }

    public void resetBounds() {
        this.lastW = 0;
    }

    private void renderMultiblock3D(@NotNull GuiGraphics graphics, int centerX, int centerY, float scale) {
        Minecraft mc = Minecraft.getInstance();
        float animSeconds = GCGuiAnimator.getCalmSeconds(mc.level, 0.0F);
        float activeYaw = this.yawDeg + (this.autoSpin && !this.dragging ? (animSeconds * 14.0F) % 360.0F : 0.0F);

        graphics.flush();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(centerX, centerY, 200.0F);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(this.pitchDeg));
        pose.mulPose(Axis.YP.rotationDegrees(activeYaw));

        Lighting.setupFor3DItems();
        MultiBufferSource.BufferSource buffer = graphics.bufferSource();
        BlockRenderDispatcher dispatcher = mc.getBlockRenderer();

        float cx = (this.boundsMinX + this.boundsMaxX) * 0.5F;
        float cy = (this.boundsMinY + this.boundsMaxY) * 0.5F;
        float cz = (this.boundsMinZ + this.boundsMaxZ) * 0.5F;

        // Subtle holographic workbench floor pad under Y=0
        drawHologramBasePlate(pose, buffer, this.boundsMinX - cx, this.boundsMaxX - cx, -cy - 0.02F, this.boundsMinZ - cz, this.boundsMaxZ - cz);

        if (this.showFormedModel && this.formedModelState != null) {
            pose.pushPose();
            pose.translate(this.formedOffsetX, this.formedOffsetY, this.formedOffsetZ);
            dispatcher.renderSingleBlock(
                    this.formedModelState,
                    pose,
                    buffer,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY
            );
            pose.popPose();
        } else {
            for (Map.Entry<BlockPos, BlockState> entry : this.blocks.entrySet()) {
                BlockPos pos = entry.getKey();
                if (pos.getY() > this.maxVisibleLayer) {
                    continue;
                }
                BlockState state = entry.getValue();
                Block block = state.getBlock();

                pose.pushPose();
                pose.translate(pos.getX() - cx, pos.getY() - cy, pos.getZ() - cz);

                // 1. Baked block model
                dispatcher.renderSingleBlock(
                        state,
                        pose,
                        buffer,
                        LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY
                );

                // 2. Render live BER/animated machine sub-models (e.g., 3x3 Solar Panel mast + array wings, Fuel Loader fittings!)
                // Skip helium3_fusion_reactor here so players can inspect all 26 individual assembly blocks layer-by-layer!
                String blockPath = BuiltInRegistries.BLOCK.getKey(block).getPath();
                GCMachineAnimRegistry.MachineAnimSpec animSpec = !"helium3_fusion_reactor".equals(blockPath)
                        ? GCMachineAnimRegistry.INSTANCE.get(blockPath)
                        : null;
                if (animSpec != null) {
                    pose.pushPose();
                    Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                            : Direction.SOUTH;
                    GCMachineAnimationRenderer.applyHorizontalFacing(pose, facing);
                    boolean isSolar = block == GCBlocks.BASIC_SOLAR_PANEL || block == GCBlocks.ADVANCED_SOLAR_PANEL;
                    GCMachineAnimationRenderer.renderSpecCuboids(
                            animSpec,
                            "active",
                            -1,
                            animSeconds,
                            true,
                            pose,
                            buffer,
                            LightTexture.FULL_BRIGHT,
                            isSolar ? -22.5F : 0.0F,
                            isSolar
                    );
                    pose.popPose();
                }

                // 3. Connect WireBlock visually to adjacent blocks in the schematic so wires never float disconnected!
                if (block instanceof WireBlock) {
                    drawWireConnections(pose, buffer, pos);
                }

                pose.popPose();
            }
        }

        buffer.endBatch();
        Lighting.setupForFlatItems();
        pose.popPose();
        RenderSystem.disableDepthTest();
    }

    private void drawWireConnections(PoseStack pose, MultiBufferSource buffer, BlockPos pos) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(WIRE_SURFACE_TEX));
        PoseStack.Pose p = pose.last();
        // Core hub + arm to every adjacent block in the schematic
        drawSolidBox(vc, p, 0.375F, 0.375F, 0.375F, 0.625F, 0.625F, 0.625F, 0xFF94A3B8);
        if (this.blocks.containsKey(pos.west())) {
            drawSolidBox(vc, p, 0.0F, 0.40F, 0.40F, 0.40F, 0.60F, 0.60F, 0xFFCBD5E1);
        }
        if (this.blocks.containsKey(pos.east())) {
            drawSolidBox(vc, p, 0.60F, 0.40F, 0.40F, 1.0F, 0.60F, 0.60F, 0xFFCBD5E1);
        }
        if (this.blocks.containsKey(pos.north())) {
            drawSolidBox(vc, p, 0.40F, 0.40F, 0.0F, 0.60F, 0.60F, 0.40F, 0xFFCBD5E1);
        }
        if (this.blocks.containsKey(pos.south())) {
            drawSolidBox(vc, p, 0.40F, 0.40F, 0.60F, 0.60F, 0.60F, 1.0F, 0xFFCBD5E1);
        }
        if (this.blocks.containsKey(pos.above())) {
            drawSolidBox(vc, p, 0.40F, 0.60F, 0.40F, 0.60F, 1.0F, 0.60F, 0xFFCBD5E1);
        }
        if (this.blocks.containsKey(pos.below())) {
            drawSolidBox(vc, p, 0.40F, 0.0F, 0.40F, 0.60F, 0.40F, 0.60F, 0xFFCBD5E1);
        }
    }

    private static void drawHologramBasePlate(PoseStack pose, MultiBufferSource buffer, float x0, float x1, float y, float z0, float z1) {
        VertexConsumer vc = buffer.getBuffer(RenderType.entityTranslucent(WIRE_SURFACE_TEX));
        PoseStack.Pose p = pose.last();
        float pad = 0.20F;
        float bx0 = x0 - pad;
        float bx1 = x1 + pad;
        float bz0 = z0 - pad;
        float bz1 = z1 + pad;
        vc.addVertex(p, bx0, y, bz0).setColor(56, 189, 248, 38).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        vc.addVertex(p, bx0, y, bz1).setColor(56, 189, 248, 38).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        vc.addVertex(p, bx1, y, bz1).setColor(56, 189, 248, 38).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
        vc.addVertex(p, bx1, y, bz0).setColor(56, 189, 248, 38).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, 0, 1, 0);
    }

    private static void drawSolidBox(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1, int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        // Top (+Y)
        quad(vc, p, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, r, g, b, 0, 1, 0);
        // Bottom (-Y)
        quad(vc, p, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, (int) (r * 0.65F), (int) (g * 0.65F), (int) (b * 0.65F), 0, -1, 0);
        // Front (+Z)
        quad(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, (int) (r * 0.88F), (int) (g * 0.88F), (int) (b * 0.88F), 0, 0, 1);
        // Back (-Z)
        quad(vc, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, (int) (r * 0.78F), (int) (g * 0.78F), (int) (b * 0.78F), 0, 0, -1);
        // Left (-X)
        quad(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), -1, 0, 0);
        // Right (+X)
        quad(vc, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, (int) (r * 0.82F), (int) (g * 0.82F), (int) (b * 0.82F), 1, 0, 0);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             int r, int g, int b, float nx, float ny, float nz) {
        vc.addVertex(p, x0, y0, z0).setColor(r, g, b, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x1, y1, z1).setColor(r, g, b, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(r, g, b, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(r, g, b, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p, nx, ny, nz);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || this.lastW <= 0) {
            return false;
        }
        int btnY = this.lastY + 3;
        if (inRect(mouseX, mouseY, this.lastX + this.lastW - 102, btnY, 18, 12)) {
            this.autoSpin = !this.autoSpin;
            return true;
        }
        if (this.sizeY > 1 && !this.showFormedModel) {
            if (inRect(mouseX, mouseY, this.lastX + this.lastW - 82, btnY, 18, 12)) {
                this.maxVisibleLayer = Math.max(0, this.maxVisibleLayer - 1);
                return true;
            }
            if (inRect(mouseX, mouseY, this.lastX + this.lastW - 62, btnY, 18, 12)) {
                this.maxVisibleLayer = Math.min(this.sizeY - 1, this.maxVisibleLayer + 1);
                return true;
            }
            if (inRect(mouseX, mouseY, this.lastX + this.lastW - 42, btnY, 36, 12)) {
                this.maxVisibleLayer = (this.maxVisibleLayer >= this.sizeY - 1) ? 0 : (this.sizeY - 1);
                return true;
            }
        } else if (inRect(mouseX, mouseY, this.lastX + this.lastW - 82, btnY, 76, 12)) {
            this.yawDeg = 32.0F;
            this.pitchDeg = 26.0F;
            this.autoSpin = true;
            return true;
        }
        int stageY = this.lastY + 19;
        if (this.formedModelState != null) {
            int toggleY = this.lastY + 18;
            int totalToggleW = this.lastW - 12;
            int leftW = (totalToggleW - 2) / 2;
            int rightW = totalToggleW - 2 - leftW;
            if (inRect(mouseX, mouseY, this.lastX + 6, toggleY, leftW, 14)) {
                this.showFormedModel = true;
                return true;
            }
            if (inRect(mouseX, mouseY, this.lastX + 6 + leftW + 2, toggleY, rightW, 14)) {
                this.showFormedModel = false;
                return true;
            }
            stageY = this.lastY + 35;
        }
        if (this.page.blueprintId().isPresent()) {
            int pBtnX = this.lastX + 6;
            int pBtnY = this.lastY + this.lastH - 18;
            int pBtnW = this.lastW - 12;
            if (inRect(mouseX, mouseY, pBtnX, pBtnY, pBtnW, 14)) {
                dev.galacticraft.mod.client.render.multiblock.IndustrialMultiblockHologramRenderer
                        .projectFromManual(this.page.blueprintId().get());
                Minecraft.getInstance().setScreen(null);
                return true;
            }
        }
        if (inRect(mouseX, mouseY, this.lastX + 6, stageY, this.lastW - 12, STAGE_HEIGHT)) {
            this.dragging = true;
            this.autoSpin = false;
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double dragX, double dragY) {
        if (!this.dragging) {
            return false;
        }
        this.yawDeg = (this.yawDeg + (float) dragX * 0.9F) % 360.0F;
        this.pitchDeg = Mth.clamp(this.pitchDeg + (float) dragY * 0.65F, -65.0F, 65.0F);
        return true;
    }

    public void mouseReleased() {
        this.dragging = false;
    }

    private static void drawToggleTab(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean active, int mx, int my) {
        boolean hovered = inRect(mx, my, x, y, w, h);
        int bg = active ? 0xFF103E3A : (hovered ? 0xFF1B3352 : 0xFF0E1B2D);
        int border = active ? 0xFF10B981 : (hovered ? 0xFF38BDF8 : 0xFF233B59);
        int textCol = active ? 0xFF6EE7B7 : (hovered ? 0xFFFFFFFF : 0xFF94A3B8);
        g.fill(x, y, x + w, y + h, bg);
        g.renderOutline(x, y, w, h, border);
        GCGuiTheme.drawScaledText(g, font, Component.literal(label), x + w / 2, y + 4, textCol, 0.70F, 1, w - 6);
    }

    private static void drawMiniButton(GuiGraphics g, Font font, int x, int y, int w, int h, String label, int mx, int my) {
        boolean hovered = inRect(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, hovered ? 0xFF1E3A5F : 0xFF132238);
        g.renderOutline(x, y, w, h, hovered ? 0xFF38BDF8 : 0xFF2B4C73);
        GCGuiTheme.drawScaledText(g, font, Component.literal(label), x + w / 2, y + 3, hovered ? 0xFFFFFFFF : 0xFFCBD5E1, 0.70F, 1, w - 4);
    }

    private static boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
