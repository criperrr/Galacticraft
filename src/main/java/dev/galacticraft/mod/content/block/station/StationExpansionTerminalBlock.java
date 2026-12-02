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

package dev.galacticraft.mod.content.block.station;

import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity;
import dev.galacticraft.mod.content.item.StationModuleItem;
import dev.galacticraft.mod.content.station.StationModuleType;
import dev.galacticraft.mod.content.station.StationStructureBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Orbital station terminal allowing players on a deployed space station to attach prefabricated
 * expansion modules (habitat wings, docking nodes, solar arrays) in addition to free block-by-block construction.
 */
public class StationExpansionTerminalBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public StationExpansionTerminalBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (!(stack.getItem() instanceof StationModuleItem moduleItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return ItemInteractionResult.SUCCESS;
        }

        Holder<CelestialBody<?, ?>> bodyHolder = serverLevel.galacticraft$getCelestialBody();
        if (bodyHolder == null || !bodyHolder.value().isSatellite()) {
            player.displayClientMessage(Component.translatable("ui.galacticraft.station_terminal.orbit_only").withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.CONSUME;
        }

        StationModuleType type = moduleItem.getModuleType();
        if (!type.isExpansionModule()) {
            player.displayClientMessage(Component.translatable("ui.galacticraft.station_terminal.core_already_deployed").withStyle(ChatFormatting.YELLOW), true);
            return ItemInteractionResult.CONSUME;
        }

        Direction preferred = player.getDirection();
        BlockPos placedAt = StationStructureBuilder.placeExpansionModule(serverLevel, pos, preferred, type);
        if (placedAt == null) {
            player.displayClientMessage(Component.translatable("ui.galacticraft.station_terminal.no_clearance").withStyle(ChatFormatting.RED), true);
            return ItemInteractionResult.CONSUME;
        }

        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        serverLevel.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.0F, 0.85F);
        player.displayClientMessage(
                Component.translatable("ui.galacticraft.station_terminal.module_attached", stack.getHoverName(), placedAt.getX(), placedAt.getY(), placedAt.getZ())
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            int ports = DockingPortBlockEntity.countDockingPorts(serverLevel, pos, 3);
            player.displayClientMessage(
                    Component.translatable("ui.galacticraft.station_terminal.status", ports).withStyle(ChatFormatting.AQUA),
                    true
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
