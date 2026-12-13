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
import dev.galacticraft.mod.telemetry.GCPerformanceTracker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;

public class GCPerfCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gcperf")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal(
                            "§6[GCPerf] Telemetry: " + (GCPerformanceTracker.isEnabled() ? "§aON" : "§cOFF (run /gcperf on to enable)")), false);
                    List<String> report = GCPerformanceTracker.buildChatReport();
                    for (String line : report) {
                        context.getSource().sendSuccess(() -> Component.literal(line), false);
                    }
                    GCPerformanceTracker.printPeriodicSummary();
                    return 1;
                })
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
}
