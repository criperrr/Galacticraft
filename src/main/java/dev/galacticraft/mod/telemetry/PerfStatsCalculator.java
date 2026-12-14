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

package dev.galacticraft.mod.telemetry;

import java.util.Arrays;
import java.util.Locale;

/**
 * Allocation-light statistical aggregator for frame durations (FPS / frame-time percentiles)
 * and server tick durations (TPS / MSPT percentiles), shared safely across client and dedicated server.
 */
public final class PerfStatsCalculator {
    private static final double NANOS_PER_MS = 1_000_000.0D;

    private PerfStatsCalculator() {
    }

    public record Summary(
            int samples,
            double avgMs,
            double minMs,
            double p95Ms,
            double p99Ms,
            double maxMs,
            double avgRate,
            double onePercentLowRate,
            double minRate,
            double maxRate
    ) {
        public static final Summary EMPTY = new Summary(0, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D);
    }

    /**
     * Summarizes {@code count} positive duration samples in nanoseconds.
     *
     * @param samplesNanos array of sample durations in nanoseconds
     * @param count        number of valid entries to read from {@code samplesNanos}
     * @param isServerTick when {@code true}, computes TPS clamped to {@code [0, 20]} using 50 ms tick budget;
     *                     when {@code false}, computes uncapped FPS from frame durations
     * @return immutable statistical summary
     */
    public static Summary summarizeDurationsNanos(long[] samplesNanos, int count, boolean isServerTick) {
        if (samplesNanos == null || count <= 0) {
            return Summary.EMPTY;
        }
        int limit = Math.min(count, samplesNanos.length);
        long[] valid = new long[limit];
        int validCount = 0;
        long sumNanos = 0L;
        for (int i = 0; i < limit; i++) {
            long ns = samplesNanos[i];
            if (ns > 0L) {
                valid[validCount++] = ns;
                sumNanos += ns;
            }
        }
        if (validCount == 0) {
            return Summary.EMPTY;
        }
        Arrays.sort(valid, 0, validCount);

        double avgMs = (sumNanos / (double) validCount) / NANOS_PER_MS;
        double minMs = valid[0] / NANOS_PER_MS;
        double maxMs = valid[validCount - 1] / NANOS_PER_MS;
        double p95Ms = percentile(valid, validCount, 0.95D) / NANOS_PER_MS;
        double p99Ms = percentile(valid, validCount, 0.99D) / NANOS_PER_MS;

        double avgRate;
        double onePercentLowRate;
        double minRate;
        double maxRate;
        if (isServerTick) {
            avgRate = Math.min(20.0D, 1000.0D / Math.max(50.0D, avgMs));
            onePercentLowRate = Math.min(20.0D, 1000.0D / Math.max(50.0D, p99Ms));
            minRate = Math.min(20.0D, 1000.0D / Math.max(50.0D, maxMs));
            maxRate = Math.min(20.0D, 1000.0D / Math.max(50.0D, minMs));
        } else {
            avgRate = avgMs > 1.0E-6D ? 1000.0D / avgMs : 0.0D;
            onePercentLowRate = p99Ms > 1.0E-6D ? 1000.0D / p99Ms : 0.0D;
            minRate = maxMs > 1.0E-6D ? 1000.0D / maxMs : 0.0D;
            maxRate = minMs > 1.0E-6D ? 1000.0D / minMs : 0.0D;
        }

        return new Summary(validCount, avgMs, minMs, p95Ms, p99Ms, maxMs, avgRate, onePercentLowRate, minRate, maxRate);
    }

    /**
     * Summarizes Minecraft's rolling server tick-duration ring buffer ({@code server.getTickTimesNanos()}).
     */
    public static Summary summarizeServerTickTimes(long[] rollingTickTimesNanos) {
        if (rollingTickTimesNanos == null || rollingTickTimesNanos.length == 0) {
            return Summary.EMPTY;
        }
        return summarizeDurationsNanos(rollingTickTimesNanos, rollingTickTimesNanos.length, true);
    }

    private static long percentile(long[] sorted, int count, double fraction) {
        int idx = (int) Math.ceil(fraction * count) - 1;
        idx = Math.clamp(idx, 0, count - 1);
        return sorted[idx];
    }

    public static String formatHeapSummary() {
        Runtime rt = Runtime.getRuntime();
        long maxBytes = rt.maxMemory();
        long totalBytes = rt.totalMemory();
        long usedBytes = totalBytes - rt.freeMemory();
        long usedMb = usedBytes / (1024L * 1024L);
        long allocMb = totalBytes / (1024L * 1024L);
        long maxMb = maxBytes / (1024L * 1024L);
        double pct = maxBytes > 0L ? (usedBytes * 100.0D) / maxBytes : 0.0D;
        return String.format(Locale.ROOT, "%d / %d MB (alloc %d MB, %.0f%%)", usedMb, maxMb, allocMb, pct);
    }

    public static String colorForFps(double fps) {
        if (fps >= 60.0D) {
            return "§a";
        }
        if (fps >= 30.0D) {
            return "§e";
        }
        return "§c";
    }

    public static String colorForMspt(double mspt) {
        if (mspt <= 25.0D) {
            return "§a";
        }
        if (mspt <= 45.0D) {
            return "§e";
        }
        return "§c";
    }
}
