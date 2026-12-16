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

package dev.galacticraft.mod.content.item;

import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.network.s2c.RoomBreachHighlightPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Handheld atmospheric diagnostic scanner that highlights room breaches and unsealed micro-leaks
 * client-side for 10 seconds.
 */
public class LeakDetectorItem extends Item {
    public static final int HIGHLIGHT_DURATION_TICKS = 200; // 10 s
    private static final int MAX_DIAGNOSTIC_NODES = 1024;

    public LeakDetectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BlockPos scanOrigin = context.getClickedPos().relative(context.getClickedFace());
            runDiagnostic(serverLevel, serverPlayer, scanOrigin);
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, @NotNull Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            runDiagnostic(serverLevel, serverPlayer, BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()));
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private void runDiagnostic(@NotNull ServerLevel level, @NotNull ServerPlayer player, @NotNull BlockPos origin) {
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            return;
        }
        RoomRecord room = registry.getRoomAt(origin);
        List<BlockPos> leaks = registry.findDiagnosticLeaks(origin, MAX_DIAGNOSTIC_NODES);

        if (!leaks.isEmpty()) {
            ServerPlayNetworking.send(player, new RoomBreachHighlightPayload(leaks, HIGHLIGHT_DURATION_TICKS, false));
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 0.75F);
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.leak_detector.leaks_found", leaks.size())
                            .withStyle(ChatFormatting.GOLD),
                    true
            );
        } else if (room != null) {
            level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 0.7F, 1.5F);
            player.displayClientMessage(
                    Component.translatable(
                            "message.galacticraft.leak_detector.sealed",
                            String.format(Locale.ROOT, "%.0f", room.pressure() * 101.3),
                            room.volume
                    ).withStyle(ChatFormatting.GREEN),
                    true
            );
        } else {
            player.displayClientMessage(
                    Component.translatable("message.galacticraft.leak_detector.no_room")
                            .withStyle(ChatFormatting.GRAY),
                    true
            );
        }
    }
}
