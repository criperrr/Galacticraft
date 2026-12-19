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
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.mod.disaster.PlanetaryDisasterManager;
import dev.galacticraft.mod.disaster.PlanetaryDisasterSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Administrative and forecast commands for planetary disasters:
 * {@code /galacticraft disaster force|clear|forecast|list|seed}.
 */
public final class GCDisasterCommand {
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_DISASTERS = (ctx, builder) -> {
        Registry<DisasterDefinition> reg = ctx.getSource().getLevel().registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        return SharedSuggestionProvider.suggestResource(reg.keySet(), builder);
    };

    private GCDisasterCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("galacticraft")
                .then(Commands.literal("disaster")
                        .then(Commands.literal("force")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("id", ResourceLocationArgument.id())
                                        .suggests(SUGGEST_DISASTERS)
                                        .executes(ctx -> force(ctx.getSource(), ResourceLocationArgument.getId(ctx, "id"), 0))
                                        .then(Commands.argument("warningTicks", IntegerArgumentType.integer(0, 24000))
                                                .executes(ctx -> force(
                                                        ctx.getSource(),
                                                        ResourceLocationArgument.getId(ctx, "id"),
                                                        IntegerArgumentType.getInteger(ctx, "warningTicks")
                                                )))))
                        .then(Commands.literal("clear")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> clear(ctx.getSource())))
                        .then(Commands.literal("forecast")
                                .executes(ctx -> forecast(ctx.getSource())))
                        .then(Commands.literal("list")
                                .executes(ctx -> list(ctx.getSource())))
                        .then(Commands.literal("seed")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("value", LongArgumentType.longArg())
                                        .executes(ctx -> setSeed(ctx.getSource(), LongArgumentType.getLong(ctx, "value")))))));
    }

    private static int force(@NotNull CommandSourceStack source, @NotNull ResourceLocation id, int warningTicks) {
        ServerLevel level = source.getLevel();
        if (!PlanetaryDisasterManager.forceDisaster(level, id, warningTicks)) {
            source.sendFailure(Component.literal("Unknown disaster ID: " + id));
            return 0;
        }
        source.sendSuccess(
                () -> Component.literal("Forced planetary disaster " + id + " (warning=" + warningTicks + "t) in " + level.dimension().location())
                        .withStyle(ChatFormatting.GOLD),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int clear(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        int cleared = PlanetaryDisasterManager.clearDisasters(level);
        source.sendSuccess(
                () -> Component.literal("Cleared " + cleared + " disaster(s) in " + level.dimension().location() + ".")
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return cleared;
    }

    private static int forecast(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        List<DisasterSnapshot> all = DisasterQuery.allInDimension(level);
        boolean orbital = PlanetaryDisasterManager.hasOrbitalForecastSupport(level);
        PlanetaryDisasterSavedData data = PlanetaryDisasterSavedData.get(level);
        if (all.isEmpty()) {
            source.sendSuccess(
                    () -> Component.literal(String.format(
                            Locale.ROOT,
                            "No active or forecasted disasters in %s (orbitalLink=%s, seed=%d, casualties=%d).",
                            level.dimension().location(),
                            orbital,
                            data.getRngSeed(),
                            data.getRecentCasualties()
                    )).withStyle(ChatFormatting.AQUA),
                    false
            );
            return Command.SINGLE_SUCCESS;
        }
        for (DisasterSnapshot snap : all) {
            source.sendSuccess(
                    () -> Component.literal(String.format(
                            Locale.ROOT,
                            "[%s/%s] %s — %ds remaining (orbitalLink=%s)",
                            snap.phase().getSerializedName().toUpperCase(Locale.ROOT),
                            snap.severity().getSerializedName().toUpperCase(Locale.ROOT),
                            snap.disasterId(),
                            Math.max(1, snap.ticksRemaining() / 20),
                            snap.orbitalEnhancedForecast()
                    )).withStyle(snap.phase().id() == 2 ? ChatFormatting.RED : ChatFormatting.GOLD),
                    false
            );
        }
        return all.size();
    }

    private static int list(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        source.sendSuccess(
                () -> Component.literal("Registered planetary disasters (" + reg.size() + ") for " + level.dimension().location() + ":")
                        .withStyle(ChatFormatting.GOLD),
                false
        );
        for (var entry : reg.entrySet()) {
            boolean matches = PlanetaryDisasterManager.matchesDimension(level, entry.getValue());
            String line = String.format(
                    Locale.ROOT,
                    "  %s [%s] %s",
                    entry.getKey().location(),
                    entry.getValue().severity().getSerializedName(),
                    matches ? "(MATCHES)" : ""
            );
            source.sendSuccess(
                    () -> Component.literal(line).withStyle(matches ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                    false
            );
        }
        return reg.size();
    }

    private static int setSeed(@NotNull CommandSourceStack source, long seed) {
        PlanetaryDisasterManager.setSeed(source.getLevel(), seed);
        source.sendSuccess(
                () -> Component.literal("Set planetary disaster storyteller seed to " + seed + ".").withStyle(ChatFormatting.AQUA),
                true
        );
        return Command.SINGLE_SUCCESS;
    }
}
