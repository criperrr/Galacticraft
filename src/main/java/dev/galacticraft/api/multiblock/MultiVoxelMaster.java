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

package dev.galacticraft.api.multiblock;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

@SuppressWarnings("UnstableApiUsage")
public interface MultiVoxelMaster {
    BlockPos getMasterPos();

    void onProxyBroken(Level level, BlockPos proxyPos, @Nullable Player player, boolean dropItems);

    InteractionResult onProxyUse(Level level, BlockPos proxyPos, Player player, BlockHitResult hit);

    default ItemInteractionResult onProxyUseItemOn(
            ItemStack stack,
            Level level,
            BlockPos proxyPos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    ItemStack getProxyCloneItemStack(LevelReader level, BlockPos proxyPos);

    default boolean isPartOfStructure(BlockPos pos) {
        return true;
    }

    default @Nullable Storage<ItemVariant> getProxyItemStorage(BlockPos proxyPos, @Nullable Direction side) {
        return null;
    }

    default @Nullable Storage<FluidVariant> getProxyFluidStorage(BlockPos proxyPos, @Nullable Direction side) {
        return null;
    }

    default @Nullable EnergyStorage getProxyEnergyStorage(BlockPos proxyPos, @Nullable Direction side) {
        return null;
    }

    /**
     * Resolves a custom outline {@link VoxelShape} for a linked proxy block at {@code proxyPos},
     * or returns {@code null} to fall back to the proxy's default {@link BoundsShape}.
     */
    default @Nullable VoxelShape getProxyShape(BlockState state, BlockGetter level, BlockPos proxyPos) {
        return null;
    }

    /**
     * Resolves a custom collision {@link VoxelShape} for a linked proxy block at {@code proxyPos},
     * defaulting to {@link #getProxyShape(BlockState, BlockGetter, BlockPos)}.
     */
    default @Nullable VoxelShape getProxyCollisionShape(BlockState state, BlockGetter level, BlockPos proxyPos) {
        return this.getProxyShape(state, level, proxyPos);
    }
}
