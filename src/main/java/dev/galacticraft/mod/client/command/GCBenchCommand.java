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

package dev.galacticraft.mod.client.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.HangarTerminalBlockEntity;
import dev.galacticraft.mod.content.block.entity.ModularRocketPartBlockEntity;
import dev.galacticraft.mod.content.entity.vehicle.Buggy;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.entity.vehicle.RocketEntity;
import dev.galacticraft.mod.telemetry.PerfStatsCalculator;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.Arrays;
import java.util.Locale;

/**
 * Client-side performance benchmarking suite ({@code /gcbench}) measuring live and timed
 * FPS, 1% low FPS, frame time percentiles, integrated-server TPS/MSPT, JVM heap, and
 * active Galacticraft 5 scene load (3D machines, modular platforms, rockets, vehicles, and planets).
 */
@Environment(EnvType.CLIENT)
public final class GCBenchCommand {
    private static final int ROLLING_FRAMES = 120;
    private static final int MAX_BENCH_FRAMES = 36_000;
    private static final int MAX_BENCH_TICKS = 1_400;

    // Rolling ring buffer for instant snapshot & HUD (zero per-frame allocation)
    private static final long[] ROLLING_FRAME_NS = new long[ROLLING_FRAMES];
    private static int rollingCursor = 0;
    private static int rollingCount = 0;
    private static long lastFrameNanos = 0L;

    // Active timed benchmark state
    private static boolean benchActive = false;
    private static long benchStartNanos = 0L;
    private static long benchEndNanos = 0L;
    private static int benchDurationSec = 10;
    private static final long[] BENCH_FRAME_NS = new long[MAX_BENCH_FRAMES];
    private static int benchFrameCount = 0;
    private static final long[] BENCH_TICK_NS = new long[MAX_BENCH_TICKS];
    private static int benchTickCount = 0;
    private static int benchLastServerTickCount = -1;

    // Live corner telemetry HUD state
    private static boolean hudEnabled = false;
    private static int hudRefreshTick = 0;
    private static String hudLine1 = "";
    private static String hudLine2 = "";
    private static String hudLine3 = "";

    private GCBenchCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> registerCommands(dispatcher));
        WorldRenderEvents.END.register(context -> onWorldRenderEnd());
        ClientTickEvents.END_CLIENT_TICK.register(GCBenchCommand::onClientTick);
        HudRenderCallback.EVENT.register(GCBenchCommand::onHudRender);
    }

    public static void resetSession() {
        benchActive = false;
        benchFrameCount = 0;
        benchTickCount = 0;
        benchLastServerTickCount = -1;
        rollingCursor = 0;
        rollingCount = 0;
        lastFrameNanos = 0L;
        hudRefreshTick = 0;
        hudLine1 = "";
        hudLine2 = "";
        hudLine3 = "";
        Arrays.fill(ROLLING_FRAME_NS, 0L);
    }

    private static void registerCommands(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(ClientCommandManager.literal("gcbench")
                .executes(ctx -> {
                    sendSnapshot(ctx.getSource());
                    return 1;
                })
                .then(ClientCommandManager.literal("status")
                        .executes(ctx -> {
                            sendSnapshot(ctx.getSource());
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("start")
                        .executes(ctx -> startBenchmark(ctx.getSource(), 10))
                        .then(ClientCommandManager.argument("seconds", IntegerArgumentType.integer(3, 60))
                                .executes(ctx -> startBenchmark(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "seconds")))
                        )
                )
                .then(ClientCommandManager.literal("stop")
                        .executes(ctx -> {
                            if (!benchActive) {
                                ctx.getSource().sendFeedback(Component.literal("§e[GCBench] No benchmark is currently running."));
                                return 0;
                            }
                            finishBenchmark(Minecraft.getInstance(), true);
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("hud")
                        .executes(ctx -> {
                            hudEnabled = !hudEnabled;
                            hudRefreshTick = 0;
                            ctx.getSource().sendFeedback(Component.literal(
                                    hudEnabled
                                            ? "§a[GCBench] Live telemetry HUD ENABLED (run /gcbench hud again to hide)."
                                            : "§e[GCBench] Live telemetry HUD DISABLED."
                            ));
                            return 1;
                        })
                )
        );
    }

    private static int startBenchmark(FabricClientCommandSource source, int seconds) {
        if (benchActive) {
            source.sendFeedback(Component.literal("§e[GCBench] A benchmark is already running! Use /gcbench stop to finish early."));
            return 0;
        }
        long now = System.nanoTime();
        benchDurationSec = seconds;
        benchStartNanos = now;
        benchEndNanos = now + seconds * 1_000_000_000L;
        benchFrameCount = 0;
        benchTickCount = 0;
        benchLastServerTickCount = -1;
        lastFrameNanos = now;
        benchActive = true;

        source.sendFeedback(Component.literal(String.format(
                Locale.ROOT,
                "§6[GCBench] §fStarted §b%ds §fclient+server benchmark. Move/look around 3D models, machines, and planets...",
                seconds
        )));
        return 1;
    }

    private static void onWorldRenderEnd() {
        long now = System.nanoTime();
        long prev = lastFrameNanos;
        lastFrameNanos = now;
        if (prev <= 0L) {
            return;
        }
        long dt = now - prev;
        // Guard against window-pause spikes > 2 seconds distorting normal stats
        if (dt <= 0L || dt > 2_000_000_000L) {
            return;
        }
        ROLLING_FRAME_NS[rollingCursor] = dt;
        rollingCursor = (rollingCursor + 1) % ROLLING_FRAMES;
        if (rollingCount < ROLLING_FRAMES) {
            rollingCount++;
        }
        if (benchActive && benchFrameCount < MAX_BENCH_FRAMES) {
            BENCH_FRAME_NS[benchFrameCount++] = dt;
        }
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        if (benchActive) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null && benchTickCount < MAX_BENCH_TICKS) {
                int tickCount = server.getTickCount();
                if (tickCount != benchLastServerTickCount) {
                    benchLastServerTickCount = tickCount;
                    long[] tickTimes = server.getTickTimesNanos();
                    if (tickTimes.length > 0) {
                        int idx = Math.floorMod(tickCount - 1, tickTimes.length);
                        long sample = tickTimes[idx];
                        if (sample > 0L) {
                            BENCH_TICK_NS[benchTickCount++] = sample;
                        }
                    }
                }
            }
            if (System.nanoTime() >= benchEndNanos) {
                finishBenchmark(mc, false);
            }
        }

        if (hudEnabled) {
            if (hudRefreshTick <= 0) {
                hudRefreshTick = 5;
                refreshHudLines(mc);
            } else {
                hudRefreshTick--;
            }
        }
    }

    private static void finishBenchmark(Minecraft mc, boolean stoppedEarly) {
        benchActive = false;
        double elapsedSec = Math.max(0.1D, (System.nanoTime() - benchStartNanos) / 1_000_000_000.0D);
        PerfStatsCalculator.Summary frameStats = PerfStatsCalculator.summarizeDurationsNanos(BENCH_FRAME_NS, benchFrameCount, false);
        PerfStatsCalculator.Summary tickStats = PerfStatsCalculator.summarizeDurationsNanos(BENCH_TICK_NS, benchTickCount, true);
        SceneCounts scene = scanScene(mc);

        String header = stoppedEarly
                ? String.format(Locale.ROOT, "§6§l[GCBench] §eStopped early (%.1fs / %ds)", elapsedSec, benchDurationSec)
                : String.format(Locale.ROOT, "§6§l[GCBench] §aBenchmark Complete (%.1fs)", elapsedSec);
        String fpsColor = PerfStatsCalculator.colorForFps(frameStats.avgRate());
        String lowColor = PerfStatsCalculator.colorForFps(frameStats.onePercentLowRate());

        String lineFps = String.format(
                Locale.ROOT,
                "§7FPS: %s%.1f avg §7| 1%% low: %s%.1f §7| min: §f%.1f §7| max: §f%.1f §8(%d frames)",
                fpsColor, frameStats.avgRate(), lowColor, frameStats.onePercentLowRate(),
                frameStats.minRate(), frameStats.maxRate(), frameStats.samples()
        );
        String lineFrameMs = String.format(
                Locale.ROOT,
                "§7Frame ms: §f%.2f avg §7| p95: §f%.2f §7| p99: §f%.2f §7| max: §f%.2f",
                frameStats.avgMs(), frameStats.p95Ms(), frameStats.p99Ms(), frameStats.maxMs()
        );
        String lineServer;
        if (tickStats.samples() > 0) {
            String msptColor = PerfStatsCalculator.colorForMspt(tickStats.avgMs());
            lineServer = String.format(
                    Locale.ROOT,
                    "§7Server: %s%.1f TPS §7| MSPT: %s%.2f avg §7| p95: §f%.2f §7| max: §f%.2f §8(%d ticks)",
                    msptColor, tickStats.avgRate(), msptColor, tickStats.avgMs(),
                    tickStats.p95Ms(), tickStats.maxMs(), tickStats.samples()
            );
        } else {
            lineServer = "§7Server: §8remote multiplayer (run /gcperf bench on server for TPS/MSPT)";
        }
        String lineScene = formatSceneLine(scene);
        String lineMem = "§7Memory: §f" + PerfStatsCalculator.formatHeapSummary();

        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(header), false);
            mc.player.displayClientMessage(Component.literal(lineFps), false);
            mc.player.displayClientMessage(Component.literal(lineFrameMs), false);
            mc.player.displayClientMessage(Component.literal(lineServer), false);
            mc.player.displayClientMessage(Component.literal(lineScene), false);
            mc.player.displayClientMessage(Component.literal(lineMem), false);
        }

        Constant.LOGGER.info(
                "[GCBench] dim={} y={} dur={}s fps_avg={} fps_1pct={} frame_avg_ms={} frame_p95_ms={} tps={} mspt_avg={} chunks={} sections={} be={} machines={} platforms={} rocket_parts={} entities={} rockets={} vehicles={} rd={}",
                scene.dimensionId, scene.playerY, String.format(Locale.ROOT, "%.1f", elapsedSec),
                String.format(Locale.ROOT, "%.1f", frameStats.avgRate()),
                String.format(Locale.ROOT, "%.1f", frameStats.onePercentLowRate()),
                String.format(Locale.ROOT, "%.2f", frameStats.avgMs()),
                String.format(Locale.ROOT, "%.2f", frameStats.p95Ms()),
                tickStats.samples() > 0 ? String.format(Locale.ROOT, "%.1f", tickStats.avgRate()) : "N/A",
                tickStats.samples() > 0 ? String.format(Locale.ROOT, "%.2f", tickStats.avgMs()) : "N/A",
                scene.loadedChunks, scene.renderedSections, scene.totalBlockEntities,
                scene.machines, scene.platforms, scene.rocketParts,
                scene.totalEntities, scene.rockets, scene.vehicles, scene.renderDistance
        );
    }

    private static void sendSnapshot(FabricClientCommandSource source) {
        Minecraft mc = Minecraft.getInstance();
        PerfStatsCalculator.Summary frameStats = PerfStatsCalculator.summarizeDurationsNanos(ROLLING_FRAME_NS, rollingCount, false);
        IntegratedServer server = mc.getSingleplayerServer();
        PerfStatsCalculator.Summary tickStats = server != null
                ? PerfStatsCalculator.summarizeServerTickTimes(server.getTickTimesNanos())
                : PerfStatsCalculator.Summary.EMPTY;
        SceneCounts scene = scanScene(mc);

        int liveFps = mc.getFps();
        double avgFps = frameStats.samples() > 0 ? frameStats.avgRate() : liveFps;
        String fpsColor = PerfStatsCalculator.colorForFps(avgFps);

        source.sendFeedback(Component.literal("§6§l[GCBench] §fLive Snapshot §8(use /gcbench start [sec] or /gcbench hud)"));
        source.sendFeedback(Component.literal(String.format(
                Locale.ROOT,
                "§7Client: %s%d FPS §8(avg %.1f, 1%% low %.1f) §7| Frame: §f%.2f ms §7(p95 %.2f) | Sections: §f%d §7| RD: §f%d",
                fpsColor, liveFps, avgFps, frameStats.onePercentLowRate(),
                frameStats.avgMs(), frameStats.p95Ms(), scene.renderedSections, scene.renderDistance
        )));
        if (tickStats.samples() > 0) {
            String msptColor = PerfStatsCalculator.colorForMspt(tickStats.avgMs());
            source.sendFeedback(Component.literal(String.format(
                    Locale.ROOT,
                    "§7Server: %s%.1f TPS §7| MSPT: %s%.2f avg §7| p95: §f%.2f §7| max: §f%.2f",
                    msptColor, tickStats.avgRate(), msptColor, tickStats.avgMs(), tickStats.p95Ms(), tickStats.maxMs()
            )));
        } else {
            source.sendFeedback(Component.literal("§7Server: §8multiplayer (use /gcperf for server TPS/MSPT)"));
        }
        source.sendFeedback(Component.literal(formatSceneLine(scene)));
        source.sendFeedback(Component.literal("§7Memory: §f" + PerfStatsCalculator.formatHeapSummary()));
    }

    private static void refreshHudLines(Minecraft mc) {
        PerfStatsCalculator.Summary frameStats = PerfStatsCalculator.summarizeDurationsNanos(ROLLING_FRAME_NS, rollingCount, false);
        IntegratedServer server = mc.getSingleplayerServer();
        PerfStatsCalculator.Summary tickStats = server != null
                ? PerfStatsCalculator.summarizeServerTickTimes(server.getTickTimesNanos())
                : PerfStatsCalculator.Summary.EMPTY;
        SceneCounts scene = scanScene(mc);

        double fps = frameStats.samples() > 0 ? frameStats.avgRate() : mc.getFps();
        String fpsColor = PerfStatsCalculator.colorForFps(fps);
        String benchTag = benchActive
                ? String.format(Locale.ROOT, " §c[REC %.0fs]", Math.max(0.0D, (benchEndNanos - System.nanoTime()) / 1_000_000_000.0D))
                : "";
        if (tickStats.samples() > 0) {
            String msptColor = PerfStatsCalculator.colorForMspt(tickStats.avgMs());
            hudLine1 = String.format(
                    Locale.ROOT,
                    "§6GC5 %s%.0f FPS §7(%.1fms) | %s%.1f TPS §7(%.1fms)%s",
                    fpsColor, fps, frameStats.avgMs(), msptColor, tickStats.avgRate(), tickStats.avgMs(), benchTag
            );
        } else {
            hudLine1 = String.format(
                    Locale.ROOT,
                    "§6GC5 %s%.0f FPS §7(%.1fms, 1%% %.0f)%s",
                    fpsColor, fps, frameStats.avgMs(), frameStats.onePercentLowRate(), benchTag
            );
        }
        hudLine2 = String.format(
                Locale.ROOT,
                "§7%s Y=%d | Chk %d Sec %d | Ent %d (R:%d V:%d)",
                scene.dimensionId, scene.playerY, scene.loadedChunks, scene.renderedSections,
                scene.totalEntities, scene.rockets, scene.vehicles
        );
        Runtime rt = Runtime.getRuntime();
        long usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L);
        long maxMb = rt.maxMemory() / (1024L * 1024L);
        hudLine3 = String.format(
                Locale.ROOT,
                "§7BE %d (Mach:%d Plat:%d Part:%d) | RAM %d/%dMB",
                scene.totalBlockEntities, scene.machines, scene.platforms, scene.rocketParts, usedMb, maxMb
        );
    }

    private static void onHudRender(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!hudEnabled || hudLine1.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }
        Font font = mc.font;
        int w1 = font.width(hudLine1);
        int w2 = font.width(hudLine2);
        int w3 = font.width(hudLine3);
        int boxW = Math.max(w1, Math.max(w2, w3)) + 10;
        int boxH = 34;
        int x = 6;
        int y = 6;
        graphics.fill(x, y, x + boxW, y + boxH, 0xB80E141E);
        graphics.renderOutline(x, y, boxW, boxH, 0xCC3B7EA8);
        graphics.drawString(font, hudLine1, x + 5, y + 4, 0xFFEAF3FF, true);
        graphics.drawString(font, hudLine2, x + 5, y + 14, 0xFFC4D4E8, true);
        graphics.drawString(font, hudLine3, x + 5, y + 24, 0xFFC4D4E8, true);
    }

    private static String formatSceneLine(SceneCounts scene) {
        return String.format(
                Locale.ROOT,
                "§7Scene: §b%s §8(Y=%d) §7| Chunks: §f%d §7| Entities: §f%d §8(R:%d V:%d) §7| BEs: §f%d §8(Mach:%d Plat:%d Part:%d)",
                scene.dimensionId, scene.playerY, scene.loadedChunks,
                scene.totalEntities, scene.rockets, scene.vehicles,
                scene.totalBlockEntities, scene.machines, scene.platforms, scene.rocketParts
        );
    }

    private record SceneCounts(
            String dimensionId,
            int playerY,
            int renderDistance,
            int loadedChunks,
            int renderedSections,
            int totalEntities,
            int rockets,
            int vehicles,
            int totalBlockEntities,
            int machines,
            int platforms,
            int rocketParts
    ) {
    }

    private static SceneCounts scanScene(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null) {
            return new SceneCounts("none", 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        String dimId = level.dimension().location().toString();
        int playerY = mc.player != null ? mc.player.getBlockY() : 0;
        int rd = mc.options.getEffectiveRenderDistance();
        int loadedChunks = level.getChunkSource().getLoadedChunksCount();
        int renderedSections = mc.levelRenderer != null ? mc.levelRenderer.countRenderedSections() : 0;

        int totalEntities = 0;
        int rockets = 0;
        int vehicles = 0;
        for (Entity entity : level.entitiesForRendering()) {
            totalEntities++;
            if (entity instanceof ModularRocketFlightEntity || entity instanceof RocketEntity) {
                rockets++;
            } else if (entity instanceof ModularVehicleEntity || entity instanceof Buggy) {
                vehicles++;
            }
        }

        int totalBe = 0;
        int machines = 0;
        int platforms = 0;
        int rocketParts = 0;
        if (mc.player != null) {
            int centerCx = SectionPos.blockToSectionCoord(mc.player.getBlockX());
            int centerCz = SectionPos.blockToSectionCoord(mc.player.getBlockZ());
            int scanRadius = Math.min(rd + 1, 20);
            for (int dx = -scanRadius; dx <= scanRadius; dx++) {
                for (int dz = -scanRadius; dz <= scanRadius; dz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(centerCx + dx, centerCz + dz);
                    if (chunk == null) {
                        continue;
                    }
                    for (BlockEntity be : chunk.getBlockEntities().values()) {
                        totalBe++;
                        if (be instanceof MachineBlockEntity) {
                            machines++;
                        } else if (be instanceof HangarTerminalBlockEntity) {
                            platforms++;
                        } else if (be instanceof ModularRocketPartBlockEntity) {
                            rocketParts++;
                        }
                    }
                }
            }
        }

        return new SceneCounts(dimId, playerY, rd, loadedChunks, renderedSections,
                totalEntities, rockets, vehicles, totalBe, machines, platforms, rocketParts);
    }
}
