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

package dev.galacticraft.mod.content.block.platform;

import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Internal contract implemented by formed 3D platform masters ({@code HangarTerminalBlockEntity},
 * {@code LandingPadTerminalBlockEntity}, {@code VehiclePadTerminalBlockEntity}) so
 * {@code PlatformProxyBlock} can resolve sub-voxel exact collision shapes in O(1) without
 * hardcoding concrete block-entity classes.
 */
public interface PlatformCollisionHost extends MultiVoxelMaster {
    /**
     * Resolves the pixel-accurate {@link VoxelShape} for a formed proxy voxel at {@code proxyPos},
     * or returns {@code null} to fall back to the proxy block's {@code BoundsShape}.
     */
    @Nullable VoxelShape resolveProxyVoxelShape(BlockState state, BlockGetter level, BlockPos proxyPos);
}
