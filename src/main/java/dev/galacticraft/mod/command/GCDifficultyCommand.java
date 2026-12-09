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

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.util.Translations;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Registers the root {@code /galacticraft difficulty [easy|normal|hardcore]} command.
 */
public final class GCDifficultyCommand {
    private static final List<String> PROFILE_NAMES = List.of(
            GCModDifficulty.EASY.getSerializedName(),
            GCModDifficulty.NORMAL.getSerializedName(),
            GCModDifficulty.HARDCORE.getSerializedName()
    );

    private static final SuggestionProvider<CommandSourceStack> DIFFICULTY_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(PROFILE_NAMES, builder);

    private GCDifficultyCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("galacticraft")
                .then(Commands.literal("difficulty")
                        .executes(context -> {
                            DifficultyProfileSavedData data = DifficultyProfileSavedData.get(context.getSource().getServer());
                            GCModDifficulty current = data.getDifficulty();
                            context.getSource().sendSuccess(
                                    () -> Component.translatable(
                                            Translations.Difficulty.COMMAND_CURRENT,
                                            Component.translatable(current.translationKey())
                                    ),
                                    false
                            );
                            return 1;
                        })
                        .then(Commands.argument("profile", StringArgumentType.word())
                                .requires(source -> source.hasPermission(2)
                                        || (source.getPlayer() != null && DifficultyProfileSavedData.canConfigure(source.getPlayer())))
                                .suggests(DIFFICULTY_SUGGESTIONS)
                                .executes(context -> {
                                    String raw = StringArgumentType.getString(context, "profile");
                                    GCModDifficulty parsed = GCModDifficulty.tryParse(raw);
                                    if (parsed == null) {
                                        context.getSource().sendFailure(Component.translatable(
                                                Translations.Difficulty.COMMAND_INVALID, raw
                                        ));
                                        return 0;
                                    }
                                    DifficultyProfileSavedData data = DifficultyProfileSavedData.get(context.getSource().getServer());
                                    data.setDifficulty(parsed);
                                    DifficultyProfileSavedData.broadcast(context.getSource().getServer());
                                    context.getSource().sendSuccess(
                                            () -> Component.translatable(
                                                    Translations.Difficulty.COMMAND_SET,
                                                    Component.translatable(parsed.translationKey())
                                            ),
                                            true
                                    );
                                    return 1;
                                })
                        )
                )
        );
    }
}
