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
import dev.galacticraft.api.rocket.part.modular.FootprintMode;
import dev.galacticraft.api.rocket.part.modular.RocketPartConfig;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.client.gui.overlay.AerospaceVisorHudOverlay;
import dev.galacticraft.mod.client.render.rocket.part.RocketPartMeshRenderer;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularRocketPartBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.RocketPartBoundsBlock;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.content.block.rocket.ModularRocketPartBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberBlock;
import dev.galacticraft.mod.content.block.special.CryogenicChamberPart;
import dev.galacticraft.mod.content.block.special.TransportTube;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext.BlockOutlineContext;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GCBlockOutlineRenderer {
    // Define the RGBA values of the block outline for translucent blocks
    private static float R = 0.15F;
    private static float G = 0.15F;
    private static float B = 0.15F;
    private static float A = 1.0F; // opaque

    // Unified dark-cyan wireframe outline for multi-voxel modular rocket parts
    private static final float ROCKET_PART_R = 0.10F;
    private static final float ROCKET_PART_G = 0.75F;
    private static final float ROCKET_PART_B = 0.85F;
    private static final float ROCKET_PART_A = 0.85F;

    // Unified emerald-cyan wireframe outline for a complete rocket assembled on a platform
    private static final float ASSEMBLED_ROCKET_R = 0.20F;
    private static final float ASSEMBLED_ROCKET_G = 0.88F;
    private static final float ASSEMBLED_ROCKET_B = 0.65F;
    private static final float ASSEMBLED_ROCKET_A = 0.90F;

    // Crisp thin outline for aimed clickable 3D machine/multiblock sub-zones
    private static final float SUBZONE_R = 0.90F;
    private static final float SUBZONE_G = 0.65F;
    private static final float SUBZONE_B = 0.13F;
    private static final float SUBZONE_A = 0.92F;

    public static boolean renderBlockOutlines(WorldRenderContext worldContext, BlockOutlineContext context) {
        if (worldContext.world() != null && worldContext.matrixStack() != null && worldContext.consumers() != null) {
            SubZoneProvider provider = AerospaceVisorHudOverlay.resolveProvider(worldContext.world(), context.blockPos());
            if (provider != null && context.entity() instanceof net.minecraft.world.entity.player.Player player) {
                net.minecraft.world.phys.HitResult hr = net.minecraft.client.Minecraft.getInstance().hitResult;
                net.minecraft.world.phys.BlockHitResult bhr = hr instanceof net.minecraft.world.phys.BlockHitResult b ? b : null;
                SubZoneDefinition aimed = SubZoneMatcher.matchPlayer(
                        player, provider.getSubZoneOrigin(), provider.getSubZoneFacing(), bhr, provider.getSubZones());
                if (aimed != null) {
                    AABB worldBox = SubZoneMatcher.localToWorld(
                            provider.getSubZoneOrigin(), provider.getSubZoneFacing(), aimed.localBounds())
                            .move(-context.cameraX(), -context.cameraY(), -context.cameraZ())
                            .inflate(0.004);
                    VertexConsumer lineConsumer = worldContext.consumers().getBuffer(RenderType.lines());
                    LevelRenderer.renderLineBox(
                            worldContext.matrixStack(),
                            lineConsumer,
                            worldBox.minX,
                            worldBox.minY,
                            worldBox.minZ,
                            worldBox.maxX,
                            worldBox.maxY,
                            worldBox.maxZ,
                            SUBZONE_R,
                            SUBZONE_G,
                            SUBZONE_B,
                            SUBZONE_A
                    );
                    return false;
                }
            }
        }
        BlockState blockState = context.blockState();
        if (blockState.getBlock() instanceof ModularRocketPartBlock || blockState.getBlock() instanceof RocketPartBoundsBlock) {
            if (worldContext.world() != null && worldContext.matrixStack() != null && worldContext.consumers() != null) {
                BlockPos blockPos = context.blockPos();
                BlockPos masterPos = blockState.getBlock() instanceof ModularRocketPartBlock
                        ? blockPos
                        : MultiblockLinkManager.getMasterPos(worldContext.world(), blockPos);
                if (masterPos != null
                        && worldContext.world().getBlockEntity(masterPos) instanceof ModularRocketPartBlockEntity partEntity) {
                    BlockPos assembledTerminalPos = partEntity.getAssembledTerminalPos();
                    if (assembledTerminalPos != null
                            && worldContext.world().getBlockEntity(assembledTerminalPos) instanceof HangarTerminalBlockEntity terminal
                            && terminal.isRocketAssembled()
                            && terminal.isPartOfAssembledRocket(masterPos)) {
                        AABB unifiedWorldBounds = terminal.computeAssembledRocketWorldBounds();
                        if (unifiedWorldBounds != null) {
                            AABB cameraBounds = unifiedWorldBounds
                                    .move(-context.cameraX(), -context.cameraY(), -context.cameraZ())
                                    .inflate(0.004);
                            VertexConsumer lineConsumer = worldContext.consumers().getBuffer(RenderType.lines());
                            LevelRenderer.renderLineBox(
                                    worldContext.matrixStack(),
                                    lineConsumer,
                                    cameraBounds.minX,
                                    cameraBounds.minY,
                                    cameraBounds.minZ,
                                    cameraBounds.maxX,
                                    cameraBounds.maxY,
                                    cameraBounds.maxZ,
                                    ASSEMBLED_ROCKET_R,
                                    ASSEMBLED_ROCKET_G,
                                    ASSEMBLED_ROCKET_B,
                                    ASSEMBLED_ROCKET_A
                            );
                            return false;
                        }
                    }

                    RocketPartConfig config = partEntity.getConfig();
                    AABB localBounds = FootprintMode.computeBoundsAABB(config);
                    AABB rotatedBounds = RocketPartMeshRenderer.rotateLocalBounds(localBounds, partEntity.getFacing(), partEntity.isHorizontal())
                            .move(
                                    masterPos.getX() - context.cameraX(),
                                    masterPos.getY() - context.cameraY(),
                                    masterPos.getZ() - context.cameraZ()
                            )
                            .inflate(0.002);
                    VertexConsumer lineConsumer = worldContext.consumers().getBuffer(RenderType.lines());
                    LevelRenderer.renderLineBox(
                            worldContext.matrixStack(),
                            lineConsumer,
                            rotatedBounds.minX,
                            rotatedBounds.minY,
                            rotatedBounds.minZ,
                            rotatedBounds.maxX,
                            rotatedBounds.maxY,
                            rotatedBounds.maxZ,
                            ROCKET_PART_R,
                            ROCKET_PART_G,
                            ROCKET_PART_B,
                            ROCKET_PART_A
                    );
                    return false;
                }
            }
        }
        if (blockState.getBlock() instanceof CryogenicChamberBlock || blockState.getBlock() instanceof CryogenicChamberPart || blockState.getBlock() instanceof TransportTube) {
            BlockPos blockPos = context.blockPos();
            VoxelShape voxelShape = blockState.getShape(worldContext.world(), blockPos, CollisionContext.of(context.entity()));
            double x0 = (double) blockPos.getX() - context.cameraX();
            double y0 = (double) blockPos.getY() - context.cameraY();
            double z0 = (double) blockPos.getZ() - context.cameraZ();
            PoseStack.Pose pose = worldContext.matrixStack().last();
            VertexConsumer vertexConsumer = worldContext.consumers().getBuffer(RenderType.lines());
            voxelShape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
                float x3 = (float) (x2 - x1);
                float y3 = (float) (y2 - y1);
                float z3 = (float) (z2 - z1);
                float L = Mth.sqrt(x3 * x3 + y3 * y3 + z3 * z3);
                vertexConsumer.addVertex(pose, (float) (x0 + x1), (float) (y0 + y1), (float) (z0 + z1)).setColor(R, G, B, A).setNormal(pose, x3 /= L, y3 /= L, z3 /= L);
                vertexConsumer.addVertex(pose, (float) (x0 + x2), (float) (y0 + y2), (float) (z0 + z2)).setColor(R, G, B, A).setNormal(pose, x3, y3, z3);
            });
            return false;
        }
        return true;
    }
}