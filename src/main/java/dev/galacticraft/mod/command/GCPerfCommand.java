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
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.telemetry.GCPerformanceTracker;
import dev.galacticraft.mod.telemetry.PerfStatsCalculator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.List;
import java.util.Locale;

public class GCPerfCommand {
    private static final int MAX_BENCH_TICKS = 1_400;

    private static boolean serverBenchActive = false;
    private static int serverBenchTargetTicks = 0;
    private static int serverBenchElapsedTicks = 0;
    private static int serverBenchCount = 0;
    private static final long[] SERVER_BENCH_NS = new long[MAX_BENCH_TICKS];
    private static CommandSourceStack serverBenchSource = null;

    public static void registerEvents() {
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetServerBench());
        ServerTickEvents.END_SERVER_TICK.register(GCPerfCommand::onServerTick);
    }

    private static void resetServerBench() {
        serverBenchActive = false;
        serverBenchTargetTicks = 0;
        serverBenchElapsedTicks = 0;
        serverBenchCount = 0;
        serverBenchSource = null;
    }

    private static void onServerTick(MinecraftServer server) {
        if (!serverBenchActive) {
            return;
        }
        serverBenchElapsedTicks++;
        long[] rolling = server.getTickTimesNanos();
        if (rolling.length > 0 && serverBenchCount < MAX_BENCH_TICKS) {
            int idx = Math.floorMod(server.getTickCount() - 1, rolling.length);
            long sample = rolling[idx];
            if (sample > 0L) {
                SERVER_BENCH_NS[serverBenchCount++] = sample;
            }
        }
        if (serverBenchElapsedTicks >= serverBenchTargetTicks) {
            finishServerBench(server);
        }
    }

    private static void finishServerBench(MinecraftServer server) {
        CommandSourceStack source = serverBenchSource;
        int samples = serverBenchCount;
        resetServerBench();

        PerfStatsCalculator.Summary stats = PerfStatsCalculator.summarizeDurationsNanos(SERVER_BENCH_NS, samples, true);
        String msptColor = PerfStatsCalculator.colorForMspt(stats.avgMs());
        ServerLevel level = source != null ? source.getLevel() : server.overworld();
        ServerSceneStats scene = scanServerLevel(level, source);

        String header = String.format(Locale.ROOT, "§6§l[GCPerf] §aServer Benchmark Complete (%d ticks)", stats.samples());
        String lineTps = String.format(
                Locale.ROOT,
                "§7Server: %s%.1f TPS §7| MSPT: %s%.2f avg §7| p95: §f%.2f §7| p99: §f%.2f §7| max: §f%.2f",
                msptColor, stats.avgRate(), msptColor, stats.avgMs(), stats.p95Ms(), stats.p99Ms(), stats.maxMs()
        );
        String lineScene = String.format(
                Locale.ROOT,
                "§7Dim: §b%s §7| Loaded Chunks: §f%d §7| Entities: §f%d §7| Nearby BEs: §f%d §8(Machines:%d)",
                scene.dimensionId, scene.loadedChunks, scene.entities, scene.blockEntities, scene.machines
        );
        String lineMem = "§7Memory: §f" + PerfStatsCalculator.formatHeapSummary();

        if (source != null) {
            source.sendSuccess(() -> Component.literal(header), false);
            source.sendSuccess(() -> Component.literal(lineTps), false);
            source.sendSuccess(() -> Component.literal(lineScene), false);
            source.sendSuccess(() -> Component.literal(lineMem), false);
        }
        Constant.LOGGER.info(
                "[GCPerf] server_bench dim={} ticks={} tps={} mspt_avg={} mspt_p95={} mspt_max={} chunks={} entities={} be={} machines={}",
                scene.dimensionId, stats.samples(),
                String.format(Locale.ROOT, "%.1f", stats.avgRate()),
                String.format(Locale.ROOT, "%.2f", stats.avgMs()),
                String.format(Locale.ROOT, "%.2f", stats.p95Ms()),
                String.format(Locale.ROOT, "%.2f", stats.maxMs()),
                scene.loadedChunks, scene.entities, scene.blockEntities, scene.machines
        );
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gcperf")
                .executes(context -> sendFullReport(context.getSource()))
                .then(Commands.literal("status")
                        .executes(context -> sendFullReport(context.getSource()))
                )
                .then(Commands.literal("bench")
                        .executes(context -> startServerBench(context.getSource(), 10))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(3, 60))
                                .executes(context -> startServerBench(context.getSource(), IntegerArgumentType.getInteger(context, "seconds")))
                        )
                )
                .then(Commands.literal("on")
                        .executes(context -> {
                            GCPerformanceTracker.setEnabled(true);
                            context.getSource().sendSuccess(() -> Component.literal("§a[GCPerf] Performance telemetry ENABLED."), false);
                            return 1;
                        })
                )
                .then(Commands.literal("off")
                        .executes(context -> {
                            GCPerformanceTracker.setEnabled(false);
                            context.getSource().sendSuccess(() -> Component.literal("§e[GCPerf] Performance telemetry DISABLED."), false);
                            return 1;
                        })
                )
                .then(Commands.literal("reset")
                        .executes(context -> {
                            GCPerformanceTracker.reset();
                            context.getSource().sendSuccess(() -> Component.literal("§a[GCPerf] Performance telemetry metrics reset! Fly to measure steady-state chunk generation."), false);
                            return 1;
                        })
                )
        );
    }

    private static int startServerBench(CommandSourceStack source, int seconds) {
        if (serverBenchActive) {
            source.sendSuccess(() -> Component.literal("§e[GCPerf] A server benchmark is already running."), false);
            return 0;
        }
        serverBenchTargetTicks = Math.min(seconds * 20, MAX_BENCH_TICKS);
        serverBenchElapsedTicks = 0;
        serverBenchCount = 0;
        serverBenchSource = source;
        serverBenchActive = true;
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "§6[GCPerf] §fStarted §b%ds §f(%d ticks) server TPS/MSPT benchmark...",
                seconds, serverBenchTargetTicks
        )), false);
        return 1;
    }

    private static int sendFullReport(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        PerfStatsCalculator.Summary stats = PerfStatsCalculator.summarizeServerTickTimes(server.getTickTimesNanos());
        String msptColor = PerfStatsCalculator.colorForMspt(stats.avgMs());
        ServerSceneStats scene = scanServerLevel(source.getLevel(), source);

        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "§6[GCPerf] §7Server: %s%.1f TPS §7| MSPT: %s%.2f avg §7| p95: §f%.2f §7| max: §f%.2f",
                msptColor, stats.avgRate(), msptColor, stats.avgMs(), stats.p95Ms(), stats.maxMs()
        )), false);
        source.sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "§7Dim: §b%s §7| Chunks: §f%d §7| Entities: §f%d §7| Nearby BEs: §f%d §8(Machines:%d) §7| RAM: §f%s",
                scene.dimensionId, scene.loadedChunks, scene.entities, scene.blockEntities, scene.machines,
                PerfStatsCalculator.formatHeapSummary()
        )), false);
        source.sendSuccess(() -> Component.literal(
                "§6[GCPerf] Worldgen Telemetry: " + (GCPerformanceTracker.isEnabled() ? "§aON" : "§cOFF (run /gcperf on)")
                        + " §8| Tip: use /gcbench for FPS+TPS+3D models"), false);
        List<String> report = GCPerformanceTracker.buildChatReport();
        for (String line : report) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        GCPerformanceTracker.printPeriodicSummary();
        return 1;
    }

    private record ServerSceneStats(String dimensionId, int loadedChunks, int entities, int blockEntities, int machines) {
    }

    private static ServerSceneStats scanServerLevel(ServerLevel level, CommandSourceStack source) {
        if (level == null) {
            return new ServerSceneStats("none", 0, 0, 0, 0);
        }
        String dimId = level.dimension().location().toString();
        int loadedChunks = level.getChunkSource().getLoadedChunksCount();
        int entities = 0;
        for (var ignored : level.getAllEntities()) {
            entities++;
        }
        int blockEntities = 0;
        int machines = 0;
        if (source != null) {
            int centerCx = SectionPos.blockToSectionCoord((int) Math.floor(source.getPosition().x));
            int centerCz = SectionPos.blockToSectionCoord((int) Math.floor(source.getPosition().z));
            int radius = Math.min(level.getServer().getPlayerList().getViewDistance(), 16);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (level.getChunk(centerCx + dx, centerCz + dz, ChunkStatus.FULL, false) instanceof LevelChunk chunk) {
                        for (BlockEntity be : chunk.getBlockEntities().values()) {
                            blockEntities++;
                            if (be instanceof MachineBlockEntity) {
                                machines++;
                            }
                        }
                    }
                }
            }
        }
        return new ServerSceneStats(dimId, loadedChunks, entities, blockEntities, machines);
    }
}
