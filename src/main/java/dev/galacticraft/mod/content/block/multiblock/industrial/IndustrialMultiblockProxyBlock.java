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

package dev.galacticraft.mod.content.block.multiblock.industrial;

import com.mojang.serialization.MapCodec;
import dev.galacticraft.api.multiblock.MultiVoxelMaster;
import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Invisible collision, interaction, and Transfer-API forwarding proxy block for formed
 * Immersive-Engineering-style industrial multiblocks.
 *
 * <p>Inherits {@link AbstractBoundsProxyBlock}'s {@code PushReaction.BLOCK}, {@code RenderShape.INVISIBLE},
 * full shade brightness ({@code 1.0F}, preventing Sodium AO blackout on overhanging 3D machine hulls),
 * and {@code MultiVoxelMaster} delegation, while resolving per-cell fitted {@link VoxelShape} bounds
 * directly from the linked master block entity.
 */
public class IndustrialMultiblockProxyBlock extends AbstractBoundsProxyBlock {
    public static final MapCodec<IndustrialMultiblockProxyBlock> CODEC = simpleCodec(IndustrialMultiblockProxyBlock::new);

    public IndustrialMultiblockProxyBlock(@NotNull Properties properties) {
        super(properties.dynamicShape());
    }

    @Override
    protected @NotNull MapCodec<? extends AbstractBoundsProxyBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level instanceof LevelReader reader) {
            MultiVoxelMaster master = MultiblockLinkManager.getMaster(reader, pos);
            if (master != null) {
                VoxelShape custom = master.getProxyShape(state, level, pos);
                if (custom != null) {
                    return custom;
                }
            }
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected @NotNull VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (level instanceof LevelReader reader) {
            MultiVoxelMaster master = MultiblockLinkManager.getMaster(reader, pos);
            if (master != null) {
                VoxelShape custom = master.getProxyCollisionShape(state, level, pos);
                if (custom != null) {
                    return custom;
                }
            }
        }
        return super.getCollisionShape(state, level, pos, context);
    }
}
