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

package dev.galacticraft.mod.content.block.machine;

import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.content.GCBlocks;
import dev.galacticraft.mod.content.block.entity.machine.VacuumMetallurgicInfuserBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMultiblockBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

/**
 * Formed master block ({@code 3x2x2} IE multiblock) for the Vacuum Metallurgical Infuser.
 */
public class VacuumMetallurgicInfuserBlock extends AbstractIndustrialMultiblockBlock {
    public static final com.mojang.serialization.MapCodec<VacuumMetallurgicInfuserBlock> CODEC = simpleCodec(VacuumMetallurgicInfuserBlock::new);
    public static final VoxelShape MASTER_NORTH_SHAPE = Block.box(0.0, 0.0, 0.5, 16.0, 16.0, 16.0);
    private static final VoxelShape[] MASTER_SHAPES = IndustrialMultiblockBlueprint.buildHorizontalShapes(MASTER_NORTH_SHAPE);

    public VacuumMetallurgicInfuserBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected @NotNull com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected @NotNull VoxelShape[] getMasterShapes() {
        return MASTER_SHAPES;
    }

    @Override
    protected @NotNull Block getCloneCoreBlock() {
        return GCBlocks.METALLURGY_CORE;
    }

    @Override
    public @NotNull MachineBlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new VacuumMetallurgicInfuserBlockEntity(pos, state);
    }
}
