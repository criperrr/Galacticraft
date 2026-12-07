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

import com.mojang.serialization.MapCodec;
import dev.galacticraft.machinelib.api.block.MachineBlock;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.api.block.MultiBlockBase;
import dev.galacticraft.mod.content.block.entity.machine.TelemetryAnalyzerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/**
 * 1x2 standing Aerospace Flight Telemetry Analyzer ({@code TELEMETRY_ANALYZER}).
 * Cross-correlates {@code RECORDED_DATA_DRIVE} flight/probe cartridges with physical planetary
 * samples and chemical reagents to synthesize Science Points and 5-Domain research progress.
 */
public class TelemetryAnalyzerBlock extends MachineBlock implements MultiBlockBase {
    private static final MapCodec<TelemetryAnalyzerBlock> CODEC = simpleCodec(TelemetryAnalyzerBlock::new);
    private static final List<BlockPos> PARTS = List.of(new BlockPos(0, 1, 0));

    public TelemetryAnalyzerBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull MachineBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TelemetryAnalyzerBlockEntity(pos, state);
    }

    @Override
    protected @NotNull VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return GCMachineShapes.STANDARD_MACHINE;
    }

    @Override
    public @Unmodifiable List<BlockPos> getOtherParts(BlockState blockState) {
        return PARTS;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null || !MachinePartBlock.canPlaceAll(context, PARTS)) {
            return null;
        }
        return state;
    }

    @Override
    public void onMultiBlockPlaced(Level level, BlockPos blockPos, BlockState blockState) {
        MachinePartBlock.placeAll(level, blockPos, PARTS);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        this.onMultiBlockPlaced(level, pos, state);
    }

    @Override
    public @NotNull BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        MachinePartBlock.removeAll(level, pos, PARTS);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            MachinePartBlock.removeAll(level, pos, PARTS);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        MachinePartBlock.removeAll(level, pos, PARTS);
        super.wasExploded(level, pos, explosion);
    }

    @Override
    public InteractionResult multiBlockUseWithoutItem(BlockState baseState, Level level, BlockPos basePos, Player player) {
        return this.useWithoutItem(baseState, level, basePos, player, null);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (isActive(state) && random.nextFloat() < 0.35F) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            double y = pos.getY() + 1.85;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0, 0.03, 0.0);
        }
    }
}
