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
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import dev.galacticraft.api.platform.PlatformSize;
import dev.galacticraft.api.platform.PlatformType;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.platform.CampusLabType;
import dev.galacticraft.mod.content.rocket.part.RocketPartCatalog;
import dev.galacticraft.mod.content.rocket.part.RocketPartFamily;
import dev.galacticraft.mod.research.ResearchCatalog;
import dev.galacticraft.mod.research.ResearchDomain;
import dev.galacticraft.mod.research.ResearchManager;
import dev.galacticraft.mod.research.ResearchNode;
import dev.galacticraft.mod.research.TeamResearchState;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * OP level 2 administrative commands under {@code /gc} for managing R&amp;D progression,
 * modular rocket part unlocks, and agency science pools:
 * <ul>
 *   <li>{@code /gc research unlock <node|all|era <1-6>>}</li>
 *   <li>{@code /gc research lock <node|all|era <1-6>>}</li>
 *   <li>{@code /gc research status}</li>
 *   <li>{@code /gc part unlock <family|all>}</li>
 *   <li>{@code /gc part lock <family|all>}</li>
 *   <li>{@code /gc science add <sp|domain|all> <amount>}</li>
 * </ul>
 */
public final class GCAdminCommand {
    private static final int MAX_SCIENCE_DELTA = 1_000_000;

    private static final SuggestionProvider<CommandSourceStack> RESEARCH_NODE_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>(ResearchCatalog.allNodes().size());
        for (ResearchNode node : ResearchCatalog.allNodes()) {
            String path = node.id().getPath();
            suggestions.add(path.startsWith("research/") ? path.substring("research/".length()) : path);
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> PART_FAMILY_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>();
        for (RocketPartFamily family : RocketPartCatalog.getInstance().allFamilies()) {
            suggestions.add(family.familyId());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SCIENCE_POOL_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>(ResearchDomain.values().length + 2);
        suggestions.add("sp");
        suggestions.add("all");
        for (ResearchDomain domain : ResearchDomain.values()) {
            suggestions.add(domain.id());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> CAMPUS_LAB_SUGGESTIONS = (ctx, builder) -> {
        List<String> suggestions = new ArrayList<>(CampusLabType.values().length + 1);
        suggestions.add("all");
        for (CampusLabType lab : CampusLabType.values()) {
            suggestions.add(lab.bayId());
        }
        return SharedSuggestionProvider.suggest(suggestions, builder);
    };

    private GCAdminCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gc")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("research")
                        .then(Commands.literal("unlock")
                                .then(Commands.literal("all")
                                        .executes(ctx -> setAllResearch(ctx, true)))
                                .then(Commands.literal("era")
                                        .then(Commands.argument("era", IntegerArgumentType.integer(1, 6))
                                                .executes(ctx -> setResearchEra(ctx, IntegerArgumentType.getInteger(ctx, "era"), true))))
                                .then(Commands.argument("node", ResourceLocationArgument.id())
                                        .suggests(RESEARCH_NODE_SUGGESTIONS)
                                        .executes(ctx -> setSingleResearch(ctx, ResourceLocationArgument.getId(ctx, "node"), true))))
                        .then(Commands.literal("lock")
                                .then(Commands.literal("all")
                                        .executes(ctx -> setAllResearch(ctx, false)))
                                .then(Commands.literal("era")
                                        .then(Commands.argument("era", IntegerArgumentType.integer(1, 6))
                                                .executes(ctx -> setResearchEra(ctx, IntegerArgumentType.getInteger(ctx, "era"), false))))
                                .then(Commands.argument("node", ResourceLocationArgument.id())
                                        .suggests(RESEARCH_NODE_SUGGESTIONS)
                                        .executes(ctx -> setSingleResearch(ctx, ResourceLocationArgument.getId(ctx, "node"), false))))
                        .then(Commands.literal("status")
                                .executes(GCAdminCommand::showResearchStatus)))
                .then(Commands.literal("part")
                        .then(Commands.literal("unlock")
                                .then(Commands.literal("all")
                                        .executes(ctx -> setAllParts(ctx, true)))
                                .then(Commands.argument("family", StringArgumentType.word())
                                        .suggests(PART_FAMILY_SUGGESTIONS)
                                        .executes(ctx -> setSinglePart(ctx, StringArgumentType.getString(ctx, "family"), true))))
                        .then(Commands.literal("lock")
                                .then(Commands.literal("all")
                                        .executes(ctx -> setAllParts(ctx, false)))
                                .then(Commands.argument("family", StringArgumentType.word())
                                        .suggests(PART_FAMILY_SUGGESTIONS)
                                        .executes(ctx -> setSinglePart(ctx, StringArgumentType.getString(ctx, "family"), false)))))
                .then(Commands.literal("science")
                        .then(Commands.literal("add")
                                .then(Commands.argument("pool", StringArgumentType.word())
                                        .suggests(SCIENCE_POOL_SUGGESTIONS)
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, MAX_SCIENCE_DELTA))
                                                .executes(ctx -> addScience(
                                                        ctx,
                                                        StringArgumentType.getString(ctx, "pool"),
                                                        IntegerArgumentType.getInteger(ctx, "amount")
                                                ))))))
                .then(Commands.literal("platform")
                        .then(Commands.literal("lab")
                                .then(Commands.literal("install")
                                        .then(Commands.argument("lab", StringArgumentType.word())
                                                .suggests(CAMPUS_LAB_SUGGESTIONS)
                                                .executes(ctx -> toggleCampusLab(ctx, StringArgumentType.getString(ctx, "lab"), true))))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("lab", StringArgumentType.word())
                                                .suggests(CAMPUS_LAB_SUGGESTIONS)
                                                .executes(ctx -> toggleCampusLab(ctx, StringArgumentType.getString(ctx, "lab"), false))))
                                .then(Commands.literal("status")
                                        .executes(GCAdminCommand::showCampusLabStatus)))));
    }

    private static @Nullable ResearchNode resolveNode(@NotNull ResourceLocation rawId) {
        ResearchNode direct = ResearchCatalog.get(rawId);
        if (direct != null) {
            return direct;
        }
        String path = rawId.getPath().toLowerCase(Locale.ROOT);
        ResearchNode byModPath = ResearchCatalog.get(Constant.id(path));
        if (byModPath != null) {
            return byModPath;
        }
        if (!path.startsWith("research/")) {
            return ResearchCatalog.get(Constant.id("research/" + path));
        }
        return null;
    }

    private static int setSingleResearch(CommandContext<CommandSourceStack> ctx, ResourceLocation rawNodeId, boolean unlock) {
        ResearchNode node = resolveNode(rawNodeId);
        if (node == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.research.unknown_node", rawNodeId.toString()));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);
        if (unlock) {
            state.unlockNode(node.id());
        } else {
            state.lockNode(node.id());
        }
        ResearchManager.broadcastToAll(server, state);
        String key = unlock
                ? "commands.galacticraft.admin.research.unlocked_node"
                : "commands.galacticraft.admin.research.locked_node";
        ctx.getSource().sendSuccess(() -> Component.translatable(key, node.id().getPath()).withStyle(unlock ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setAllResearch(CommandContext<CommandSourceStack> ctx, boolean unlock) {
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);
        int count = 0;
        for (ResearchNode node : ResearchCatalog.allNodes()) {
            boolean changed = unlock ? state.unlockNode(node.id()) : state.lockNode(node.id());
            if (changed) {
                count++;
            }
        }
        ResearchManager.broadcastToAll(server, state);
        int finalCount = count;
        String key = unlock
                ? "commands.galacticraft.admin.research.unlocked_all"
                : "commands.galacticraft.admin.research.locked_all";
        ctx.getSource().sendSuccess(() -> Component.translatable(key, finalCount).withStyle(unlock ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setResearchEra(CommandContext<CommandSourceStack> ctx, int era, boolean unlock) {
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);
        int count = 0;
        for (ResearchNode node : ResearchCatalog.allNodes()) {
            if (unlock ? node.era() <= era : node.era() >= era) {
                boolean changed = unlock ? state.unlockNode(node.id()) : state.lockNode(node.id());
                if (changed) {
                    count++;
                }
            }
        }
        ResearchManager.broadcastToAll(server, state);
        int finalCount = count;
        String key = unlock
                ? "commands.galacticraft.admin.research.unlocked_era"
                : "commands.galacticraft.admin.research.locked_era";
        ctx.getSource().sendSuccess(() -> Component.translatable(key, era, finalCount).withStyle(unlock ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int showResearchStatus(CommandContext<CommandSourceStack> ctx) {
        TeamResearchState state = ResearchManager.get(ctx.getSource().getServer());
        int unlocked = state.getUnlockedNodes().size();
        int total = ResearchCatalog.allNodes().size();
        StringBuilder domains = new StringBuilder();
        for (ResearchDomain d : ResearchDomain.values()) {
            if (!domains.isEmpty()) {
                domains.append(", ");
            }
            domains.append(d.shortCode()).append("=").append(state.getDomainPoints(d));
        }
        ctx.getSource().sendSuccess(() -> Component.translatable(
                "commands.galacticraft.admin.research.status",
                unlocked,
                total,
                state.getSciencePoints(),
                domains.toString(),
                state.getUnlockedPartOverrides().size(),
                state.getLockedPartOverrides().size()
        ).withStyle(ChatFormatting.AQUA), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setSinglePart(CommandContext<CommandSourceStack> ctx, String rawFamily, boolean unlock) {
        String normalized = rawFamily.toLowerCase(Locale.ROOT);
        RocketPartFamily family = RocketPartCatalog.getInstance().getFamily(normalized);
        if (family == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.part.unknown_family", rawFamily));
            return 0;
        }
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);
        if (unlock) {
            state.unlockPartFamily(normalized);
        } else {
            state.lockPartFamily(normalized);
        }
        ResearchManager.broadcastToAll(server, state);
        String key = unlock
                ? "commands.galacticraft.admin.part.unlocked"
                : "commands.galacticraft.admin.part.locked";
        ctx.getSource().sendSuccess(() -> Component.translatable(key, normalized).withStyle(unlock ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setAllParts(CommandContext<CommandSourceStack> ctx, boolean unlock) {
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);
        int count = 0;
        for (RocketPartFamily family : RocketPartCatalog.getInstance().allFamilies()) {
            boolean changed = unlock
                    ? state.unlockPartFamily(family.familyId())
                    : state.lockPartFamily(family.familyId());
            if (changed) {
                count++;
            }
        }
        ResearchManager.broadcastToAll(server, state);
        int finalCount = count;
        String key = unlock
                ? "commands.galacticraft.admin.part.unlocked_all"
                : "commands.galacticraft.admin.part.locked_all";
        ctx.getSource().sendSuccess(() -> Component.translatable(key, finalCount).withStyle(unlock ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int addScience(CommandContext<CommandSourceStack> ctx, String rawPool, int amount) {
        String pool = rawPool.toLowerCase(Locale.ROOT);
        MinecraftServer server = ctx.getSource().getServer();
        TeamResearchState state = ResearchManager.get(server);

        if ("sp".equals(pool) || "primary".equals(pool)) {
            int next = state.addSciencePoints(amount);
            ResearchManager.broadcastToAll(server, state);
            ctx.getSource().sendSuccess(() -> Component.translatable(
                    "commands.galacticraft.admin.science.added_sp", amount, next
            ).withStyle(ChatFormatting.AQUA), true);
            return Command.SINGLE_SUCCESS;
        }

        if ("all".equals(pool)) {
            state.addSciencePoints(amount);
            for (ResearchDomain d : ResearchDomain.values()) {
                state.addDomainPoints(d, amount);
            }
            ResearchManager.broadcastToAll(server, state);
            ctx.getSource().sendSuccess(() -> Component.translatable(
                    "commands.galacticraft.admin.science.added_all", amount, amount
            ).withStyle(ChatFormatting.AQUA), true);
            return Command.SINGLE_SUCCESS;
        }

        ResearchDomain matched = null;
        for (ResearchDomain d : ResearchDomain.values()) {
            if (d.id().equals(pool) || d.shortCode().equalsIgnoreCase(pool)) {
                matched = d;
                break;
            }
        }
        if (matched == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.science.unknown_pool", rawPool));
            return 0;
        }
        ResearchDomain domain = matched;
        int next = state.addDomainPoints(domain, amount);
        ResearchManager.broadcastToAll(server, state);
        ctx.getSource().sendSuccess(() -> Component.translatable(
                "commands.galacticraft.admin.science.added_domain", amount, domain.id(), next
        ).withStyle(ChatFormatting.AQUA), true);
        return Command.SINGLE_SUCCESS;
    }

    private static @Nullable HangarTerminalBlockEntity findNearestFormedV11Terminal(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Vec3 origin = source.getPosition();
        BlockPos originBlock = BlockPos.containing(origin);
        int centerChunkX = originBlock.getX() >> 4;
        int centerChunkZ = originBlock.getZ() >> 4;
        HangarTerminalBlockEntity nearest = null;
        double bestDistSq = 96.0D * 96.0D;

        for (int cx = centerChunkX - 6; cx <= centerChunkX + 6; cx++) {
            for (int cz = centerChunkZ - 6; cz <= centerChunkZ + 6; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof HangarTerminalBlockEntity terminal
                            && terminal.isFormed()
                            && terminal.getPlatformType() == PlatformType.VERTICAL
                            && terminal.getPlatformSize() == PlatformSize.SIZE_11X11) {
                        double distSq = terminal.getBlockPos().distToCenterSqr(origin);
                        if (distSq < bestDistSq) {
                            bestDistSq = distSq;
                            nearest = terminal;
                        }
                    }
                }
            }
        }
        return nearest;
    }

    private static int toggleCampusLab(CommandContext<CommandSourceStack> ctx, String rawTarget, boolean install) {
        HangarTerminalBlockEntity terminal = findNearestFormedV11Terminal(ctx.getSource());
        if (terminal == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.platform.no_v11"));
            return 0;
        }
        String normalized = rawTarget.toLowerCase(Locale.ROOT);
        int deltaMask;
        Component label;
        if ("all".equals(normalized)) {
            deltaMask = CampusLabType.ALL_MASK;
            label = Component.literal("all (NE, NW, SE, SW)");
        } else {
            CampusLabType lab = CampusLabType.byBayId(normalized);
            if (lab == null) {
                lab = CampusLabType.byModelKey(normalized);
            }
            if (lab == null) {
                ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.platform.unknown_lab", rawTarget));
                return 0;
            }
            deltaMask = lab.bitMask();
            label = Component.translatable(lab.translationKey());
        }
        int current = terminal.getInstalledCampusLabMask();
        int next = install ? (current | deltaMask) : (current & ~deltaMask);
        terminal.setInstalledCampusLabMask(next);
        String key = install
                ? "commands.galacticraft.admin.platform.lab_installed"
                : "commands.galacticraft.admin.platform.lab_removed";
        Component finalLabel = label;
        ctx.getSource().sendSuccess(
                () -> Component.translatable(key, finalLabel).withStyle(install ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int showCampusLabStatus(CommandContext<CommandSourceStack> ctx) {
        HangarTerminalBlockEntity terminal = findNearestFormedV11Terminal(ctx.getSource());
        if (terminal == null) {
            ctx.getSource().sendFailure(Component.translatable("commands.galacticraft.admin.platform.no_v11"));
            return 0;
        }
        int mask = terminal.getInstalledCampusLabMask();
        List<String> active = new ArrayList<>();
        for (CampusLabType lab : CampusLabType.values()) {
            if (lab.isActiveIn(mask)) {
                active.add(lab.bayId().toUpperCase(Locale.ROOT));
            }
        }
        String summary = active.isEmpty() ? "none" : String.join(", ", active);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("commands.galacticraft.admin.platform.lab_status", summary, active.size(), CampusLabType.values().length)
                        .withStyle(ChatFormatting.AQUA),
                false
        );
        return Command.SINGLE_SUCCESS;
    }
}
