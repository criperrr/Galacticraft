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

import com.mojang.serialization.MapCodec;
import dev.galacticraft.mod.content.block.entity.station.DockingPortBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Horizontal orbital docking collar for {@code ModularRocketFlightEntity} arrival,
 * soft-capture alignment, and hard-docking on space stations.
 */
public class DockingPortBlock extends BaseEntityBlock {
    public static final MapCodec<DockingPortBlock> CODEC = simpleCodec(DockingPortBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DockingStatus> STATUS = EnumProperty.create("status", DockingStatus.class);

    public enum DockingStatus implements StringRepresentable {
        IDLE("idle"),
        APPROACHING("approaching"),
        DOCKED("docked");

        private final String serializedName;

        DockingStatus(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public @NotNull String getSerializedName() {
            return this.serializedName;
        }
    }

    public DockingPortBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.EAST)
                .setValue(STATUS, DockingStatus.IDLE));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STATUS);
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
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DockingPortBlockEntity(pos, state);
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof DockingPortBlockEntity port) {
            ModularRocketFlightEntity dockedRocket = port.getDockedRocket(serverLevel);
            if (dockedRocket != null && !player.isShiftKeyDown()) {
                if (player instanceof ServerPlayer serverPlayer && dockedRocket.boardFromDockingPort(serverPlayer)) {
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(Component.translatable("ui.galacticraft.docking_port.rocket_full").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }

            boolean corridorClear = port.isApproachCorridorClear(serverLevel, 3, 12);
            DockingStatus status = state.getValue(STATUS);
            ChatFormatting color = !corridorClear ? ChatFormatting.RED
                    : (status == DockingStatus.DOCKED ? ChatFormatting.GREEN : ChatFormatting.AQUA);
            String key = !corridorClear
                    ? "ui.galacticraft.docking_port.obstructed"
                    : switch (status) {
                        case IDLE -> "ui.galacticraft.docking_port.ready";
                        case APPROACHING -> "ui.galacticraft.docking_port.approaching";
                        case DOCKED -> "ui.galacticraft.docking_port.docked";
                    };
            player.displayClientMessage(Component.translatable(key, state.getValue(FACING).getSerializedName()).withStyle(color), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
