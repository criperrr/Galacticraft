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
import dev.galacticraft.mod.content.block.entity.machine.MeteorDeflectorBlockEntity;
import dev.galacticraft.mod.disaster.MeteorDeflectorRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Tier-2 planetary defense emitter that draws TRE power to intercept falling meteors,
 * volcanic ejecta, orbital debris, and disaster lightning within a 32-block radius.
 */
public class MeteorDeflectorBlock extends MachineBlock {
    private static final MapCodec<MeteorDeflectorBlock> CODEC = simpleCodec(MeteorDeflectorBlock::new);

    public MeteorDeflectorBlock(Properties settings) {
        super(settings);
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable MachineBlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MeteorDeflectorBlockEntity(pos, state);
    }

    @Override
    public @NotNull InteractionResult useWithoutItem(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hit
    ) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MeteorDeflectorBlockEntity deflector) {
            long stored = deflector.energyStorage().getAmount();
            long cap = deflector.energyStorage().getCapacity();
            boolean armed = stored >= MeteorDeflectorBlockEntity.INTERCEPT_ENERGY_COST;
            ChatFormatting color = armed ? ChatFormatting.AQUA : ChatFormatting.GOLD;
            player.displayClientMessage(
                    Component.translatable(
                            "message.galacticraft.meteor_deflector.status",
                            stored,
                            cap,
                            MeteorDeflectorRegistry.DEFENSE_RADIUS,
                            deflector.getInterceptCount()
                    ).withStyle(color),
                    true
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof MeteorDeflectorBlockEntity deflector) {
            long cap = Math.max(1L, deflector.energyStorage().getCapacity());
            return (int) Math.min(15L, (deflector.energyStorage().getAmount() * 15L) / cap);
        }
        return 0;
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level world, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (isActive(state) && random.nextInt(4) == 0) {
            world.addParticle(
                    ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + 0.5D + (random.nextDouble() - 0.5D) * 0.4D,
                    pos.getY() + 1.05D,
                    pos.getZ() + 0.5D + (random.nextDouble() - 0.5D) * 0.4D,
                    0.0D, 0.08D, 0.0D
            );
        }
    }
}
