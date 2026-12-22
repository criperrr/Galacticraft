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
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.galacticraft.api.disaster.DisasterDefinition;
import dev.galacticraft.api.disaster.DisasterQuery;
import dev.galacticraft.api.disaster.DisasterSnapshot;
import dev.galacticraft.api.registry.AddonRegistries;
import dev.galacticraft.mod.disaster.DisasterIntensityCategory;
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
                                        .executes(ctx -> force(ctx.getSource(), ResourceLocationArgument.getId(ctx, "id"), 0, -1.0F))
                                        .then(Commands.argument("warningTicks", IntegerArgumentType.integer(0, 24000))
                                                .executes(ctx -> force(
                                                        ctx.getSource(),
                                                        ResourceLocationArgument.getId(ctx, "id"),
                                                        IntegerArgumentType.getInteger(ctx, "warningTicks"),
                                                        -1.0F
                                                ))
                                                .then(Commands.argument("intensityScale", FloatArgumentType.floatArg(
                                                                DisasterIntensityCategory.MIN_SCALE,
                                                                DisasterIntensityCategory.MAX_SCALE
                                                        ))
                                                        .executes(ctx -> force(
                                                                ctx.getSource(),
                                                                ResourceLocationArgument.getId(ctx, "id"),
                                                                IntegerArgumentType.getInteger(ctx, "warningTicks"),
                                                                FloatArgumentType.getFloat(ctx, "intensityScale")
                                                        ))))))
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

    private static int force(
            @NotNull CommandSourceStack source,
            @NotNull ResourceLocation id,
            int warningTicks,
            float intensityScaleOverride
    ) {
        ServerLevel level = source.getLevel();
        if (!PlanetaryDisasterManager.forceDisaster(level, id, warningTicks, intensityScaleOverride)) {
            source.sendFailure(Component.literal("Unknown disaster ID: " + id));
            return 0;
        }
        float actualScale = PlanetaryDisasterManager.getInstanceIntensityScale(level, id);
        DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(actualScale);
        source.sendSuccess(
                () -> Component.literal(String.format(
                                Locale.ROOT,
                                "Forced planetary disaster %s [%s %.2fx] (warning=%dt) in %s",
                                id,
                                cat.badgeLabel(),
                                actualScale,
                                warningTicks,
                                level.dimension().location()
                        ))
                        .withStyle(cat.chatColor()),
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
                    () -> Component.literal("No active or forecast planetary disasters in " + level.dimension().location()
                                    + " (orbitalForecast=" + orbital + ", recentCasualties=" + data.getRecentCasualties() + ").")
                            .withStyle(ChatFormatting.AQUA),
                    false
            );
            return Command.SINGLE_SUCCESS;
        }
        boolean hideTimer = dev.galacticraft.mod.difficulty.DifficultyProfileSavedData.get(level).getDifficulty()
                == dev.galacticraft.api.difficulty.GCModDifficulty.HARDCORE && source.isPlayer();
        for (DisasterSnapshot snap : all) {
            float scale = PlanetaryDisasterManager.getInstanceIntensityScale(level, snap.disasterId());
            DisasterIntensityCategory cat = DisasterIntensityCategory.fromScale(scale);
            int sec = Math.max(1, snap.ticksRemaining() / 20);
            source.sendSuccess(
                    () -> Component.literal(hideTimer
                                    ? String.format(
                                            Locale.ROOT,
                                            "[%s] %s (%s, %s) (orbital=%s)",
                                            snap.phase().name(),
                                            snap.disasterId(),
                                            cat.badgeLabel(),
                                            snap.severity().name(),
                                            snap.orbitalEnhancedForecast()
                                    )
                                    : String.format(
                                            Locale.ROOT,
                                            "[%s] %s (%s %.2fx, %s) - %ds remaining (orbital=%s)",
                                            snap.phase().name(),
                                            snap.disasterId(),
                                            cat.badgeLabel(),
                                            scale,
                                            snap.severity().name(),
                                            sec,
                                            snap.orbitalEnhancedForecast()
                                    ))
                            .withStyle(cat.chatColor()),
                    false
            );
        }
        return all.size();
    }

    private static int list(@NotNull CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Registry<DisasterDefinition> reg = level.registryAccess().registryOrThrow(AddonRegistries.DISASTER);
        int count = 0;
        for (var entry : reg.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            DisasterDefinition def = entry.getValue();
            boolean matches = PlanetaryDisasterManager.matchesDimension(level, def);
            source.sendSuccess(
                    () -> Component.literal(String.format(
                                    Locale.ROOT,
                                    " - %s [%s] weight=%.1f matchesHere=%s",
                                    id,
                                    def.severity().name(),
                                    def.weight(),
                                    matches
                            ))
                            .withStyle(matches ? ChatFormatting.YELLOW : ChatFormatting.GRAY),
                    false
            );
            count++;
        }
        final int total = count;
        source.sendSuccess(
                () -> Component.literal("Total registered disasters: " + total).withStyle(ChatFormatting.AQUA),
                false
        );
        return total;
    }

    private static int setSeed(@NotNull CommandSourceStack source, long seed) {
        PlanetaryDisasterManager.setSeed(source.getLevel(), seed);
        source.sendSuccess(
                () -> Component.literal("Updated disaster storyteller RNG seed to " + seed + " for "
                                + source.getLevel().dimension().location())
                        .withStyle(ChatFormatting.GREEN),
                true
        );
        return Command.SINGLE_SUCCESS;
    }
}
