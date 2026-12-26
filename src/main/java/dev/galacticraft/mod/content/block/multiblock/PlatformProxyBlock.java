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

package dev.galacticraft.mod.content.block.multiblock;

import com.mojang.serialization.MapCodec;
import dev.galacticraft.api.multiblock.BoundsShape;
import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.PlatformCollisionRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PlatformProxyBlock extends AbstractBoundsProxyBlock {
    public static final MapCodec<PlatformProxyBlock> CODEC = simpleCodec(PlatformProxyBlock::new);

    public PlatformProxyBlock(Properties properties) {
        super(properties.dynamicShape());
    }

    @Override
    protected @NotNull MapCodec<? extends PlatformProxyBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape exact = resolveExactShape(state, level, pos);
        return exact != null ? exact : super.getShape(state, level, pos, context);
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape exact = resolveExactShape(state, level, pos);
        return exact != null ? exact : super.getCollisionShape(state, level, pos, context);
    }

    private static @Nullable VoxelShape resolveExactShape(BlockState state, BlockGetter level, BlockPos pos) {
        BoundsShape fallback = state.getValue(SHAPE);
        if (fallback == BoundsShape.OPEN_HATCH) {
            return null;
        }
        if (!(level instanceof LevelReader reader)) {
            return null;
        }
        MultiVoxelMaster master = MultiblockLinkManager.getMaster(reader, pos);
        if (!(master instanceof HangarTerminalBlockEntity terminal) || !terminal.isFormed()) {
            return null;
        }
        if (fallback == BoundsShape.ELEVATOR_FLOOR) {
            if (level instanceof net.minecraft.world.level.Level actualLevel) {
                PlatformCollisionRegistry.ElevatorTrack track = PlatformCollisionRegistry.getElevatorTrack(
                        terminal.getPlatformType(),
                        terminal.getPlatformSize()
                );
                BlockPos padCenter = terminal.getPadCenterPos();
                if (track != null && padCenter != null) {
                    double floorTopLocalY = track.sampleFloorTopY(actualLevel.getGameTime());
                    return PlatformCollisionRegistry.buildElevatorFloorShape(floorTopLocalY, pos.getY() - padCenter.getY());
                }
            }
            return null;
        }
        return PlatformCollisionRegistry.getExactVoxelShape(
                terminal.getPlatformType(),
                terminal.getPlatformSize(),
                terminal.getFacing(),
                terminal.getPadCenterPos(),
                pos
        );
    }
}
