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
import dev.galacticraft.mod.content.block.multiblock.AbstractBoundsProxyBlock;
import org.jetbrains.annotations.NotNull;

/**
 * Invisible collision, interaction, and Transfer-API forwarding proxy block for formed
 * Immersive-Engineering-style industrial multiblocks.
 *
 * <p>Inherits {@link AbstractBoundsProxyBlock}'s {@code PushReaction.BLOCK}, {@code RenderShape.INVISIBLE},
 * full shade brightness ({@code 1.0F}, preventing Sodium AO blackout on overhanging 3D machine hulls),
 * and {@code MultiVoxelMaster} delegation.
 */
public class IndustrialMultiblockProxyBlock extends AbstractBoundsProxyBlock {
    public static final MapCodec<IndustrialMultiblockProxyBlock> CODEC = simpleCodec(IndustrialMultiblockProxyBlock::new);

    public IndustrialMultiblockProxyBlock(@NotNull Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<? extends AbstractBoundsProxyBlock> codec() {
        return CODEC;
    }
}
