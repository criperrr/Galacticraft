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

package dev.galacticraft.mod.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.network.s2c.RoomBreachHighlightPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Room atmosphere diagnostic and administrative commands:
 * {@code /galacticraft room inspect|list|repressurize} and {@code /galacticraft atmosphere debug}.
 */
public final class GCRoomCommand {
    private GCRoomCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("galacticraft")
                .then(Commands.literal("room")
                        .then(Commands.literal("inspect")
                                .executes(ctx -> inspectRoom(ctx.getSource())))
                        .then(Commands.literal("list")
                                .executes(ctx -> listRooms(ctx.getSource())))
                        .then(Commands.literal("repressurize")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> repressurizeRoom(ctx.getSource()))))
                .then(Commands.literal("atmosphere")
                        .then(Commands.literal("debug")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> debugAtmosphere(ctx.getSource())))));
    }

    private static int inspectRoom(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            source.sendFailure(Component.literal("Room registry unavailable in this dimension."));
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        RoomRecord room = registry.getRoomAt(pos);
        if (room == null) {
            source.sendSuccess(() -> Component.literal("No pressurized room at " + pos.toShortString() + ".").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        String summary = String.format(
                Locale.ROOT,
                "Room #%d | state=%s | P=%.2f atm (%.0f kPa) | O2=%.0f%% | n=%.1f/%d AU | sealers=%d | breaches=%d | bitset=%s",
                room.id,
                room.state.getSerializedName(),
                room.pressure(),
                room.pressure() * 101.3,
                room.breathableFraction * 100.0,
                room.airUnits,
                room.volume,
                room.sealers.size(),
                room.breaches.size(),
                room.bitSetBreathable
        );
        source.sendSuccess(() -> Component.literal(summary).withStyle(ChatFormatting.AQUA), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int listRooms(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            source.sendFailure(Component.literal("Room registry unavailable."));
            return 0;
        }
        Collection<RoomRecord> rooms = registry.getAllRooms();
        if (rooms.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No registered rooms in " + level.dimension().location() + ".").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Rooms in " + level.dimension().location() + " (" + rooms.size() + "):").withStyle(ChatFormatting.GOLD), false);
        for (RoomRecord room : rooms) {
            String line = String.format(
                    Locale.ROOT,
                    "  #%d [%s] P=%.2f atm O2=%.0f%% V=%d breaches=%d center=(%d,%d,%d)",
                    room.id,
                    room.state.getSerializedName(),
                    room.pressure(),
                    room.breathableFraction * 100.0,
                    room.volume,
                    room.breaches.size(),
                    (room.minX + room.maxX) / 2,
                    (room.minY + room.maxY) / 2,
                    (room.minZ + room.maxZ) / 2
            );
            source.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.WHITE), false);
        }
        return rooms.size();
    }

    private static int repressurizeRoom(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            source.sendFailure(Component.literal("Room registry unavailable."));
            return 0;
        }
        BlockPos pos = BlockPos.containing(source.getPosition());
        RoomRecord room = registry.getRoomAt(pos);
        if (room == null) {
            source.sendFailure(Component.literal("No registered room at " + pos.toShortString() + "."));
            return 0;
        }
        registry.forceRepressurize(room);
        source.sendSuccess(() -> Component.literal("Repressurized Room #" + room.id + " to 1.00 atm.").withStyle(ChatFormatting.GREEN), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int debugAtmosphere(@NotNull CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }
        ServerLevel level = source.getLevel();
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            source.sendFailure(Component.literal("Room registry unavailable."));
            return 0;
        }
        List<BlockPos> shellPositions = registry.collectNearbyShellDebugPositions(player.blockPosition(), 32.0, RoomBreachHighlightPayload.MAX_POSITIONS);
        ServerPlayNetworking.send(player, new RoomBreachHighlightPayload(shellPositions, 400, true));
        source.sendSuccess(() -> Component.literal("Highlighting " + shellPositions.size() + " room shell/breach blocks for 20s.").withStyle(ChatFormatting.AQUA), false);
        return Command.SINGLE_SUCCESS;
    }
}
