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

package dev.galacticraft.mod.client.gui.overlay;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.vehicle.VehicleConfiguration;
import dev.galacticraft.api.wear.WearState;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.mod.client.difficulty.ClientDifficultyState;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.entity.vehicle.ModularRocketFlightEntity;
import dev.galacticraft.mod.content.entity.vehicle.ModularVehicleEntity;
import dev.galacticraft.mod.content.item.SensorGlassesItem;
import dev.galacticraft.mod.network.c2s.SensorMachineTelemetryProbePayload;
import dev.galacticraft.mod.network.s2c.SensorMachineTelemetrySyncPayload;
import dev.galacticraft.mod.wear.MachineMaintenanceHandler;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Create-style Aerospace Engineer's Telemetry Goggles inspection overlay rendered next to the
 * crosshair whenever the player wears {@link SensorGlassesItem} (in helmet OR accessory slot 4..7)
 * and looks at a Galacticraft machine, multiblock proxy, modular vehicle, or modular rocket.
 * <p>
 * Uses a lightweight 4 Hz server probe ({@link SensorMachineTelemetryProbePayload}) so in-world
 * machine energy and fluid storage readings stay 100% live and accurate even with no GUI open,
 * while caching formatted {@link Component} lines to keep per-frame HUD allocations at zero.
 */
@Environment(EnvType.CLIENT)
public final class SensorGogglesHudOverlay {
    private static final int MAX_LINES = 5;
    private static final Component[] CACHED_LINES = new Component[MAX_LINES];
    private static final int[] LINE_COLOR = new int[MAX_LINES];
    private static final Component LABEL_MAINT_EASY = Component.literal("MAINT: 100% [EASY]");
    private static final Component LABEL_SYNCING = Component.literal("SYNCING TELEMETRY...");

    private static @Nullable SensorMachineTelemetrySyncPayload latestMachineSync = null;
    private static @Nullable BlockPos lastProbedPos = null;
    private static int probeCooldownTicks = 0;

    // Zero-alloc per-frame cache signature
    private static long lastCacheHash = Long.MIN_VALUE;
    private static int cachedLineCount = 0;

    private SensorGogglesHudOverlay() {
    }

    public static void onSync(@NotNull SensorMachineTelemetrySyncPayload payload) {
        latestMachineSync = payload;
        lastCacheHash = Long.MIN_VALUE;
    }

    public static void reset() {
        latestMachineSync = null;
        lastProbedPos = null;
        probeCooldownTicks = 0;
        lastCacheHash = Long.MIN_VALUE;
        cachedLineCount = 0;
    }

    public static void clientTick(@NotNull Minecraft mc) {
        if (probeCooldownTicks > 0) {
            probeCooldownTicks--;
        }
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null || mc.screen != null || !SensorGlassesItem.isWearing(player)) {
            lastProbedPos = null;
            return;
        }
        if (mc.hitResult instanceof BlockHitResult blockHit) {
            MachineBlockEntity machine = MachineMaintenanceHandler.resolveMachine(mc.level, blockHit.getBlockPos());
            if (machine != null) {
                BlockPos machinePos = machine.getBlockPos();
                boolean switched = lastProbedPos == null || !lastProbedPos.equals(machinePos);
                if (switched || probeCooldownTicks <= 0) {
                    lastProbedPos = machinePos.immutable();
                    probeCooldownTicks = 5; // 4 Hz live sync
                    ClientPlayNetworking.send(new SensorMachineTelemetryProbePayload(lastProbedPos));
                }
                return;
            }
        }
        lastProbedPos = null;
    }

    public static void onHudRender(@NotNull GuiGraphics graphics, @NotNull DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.options.hideGui || mc.level == null || player == null || mc.screen != null) {
            return;
        }
        if (!SensorGlassesItem.isWearing(player)) {
            return;
        }
        if (dev.galacticraft.mod.content.item.AerospaceVisorItem.isActive(player)
                && AerospaceVisorHudOverlay.isAimingAtSubZoneProvider(mc)) {
            return;
        }
        HitResult hit = mc.hitResult;
        if (hit == null || hit.getType() == HitResult.Type.MISS) {
            return;
        }

        Component header = null;
        int lineCount = 0;

        if (hit instanceof BlockHitResult blockHit) {
            MachineBlockEntity machine = MachineMaintenanceHandler.resolveMachine(mc.level, blockHit.getBlockPos());
            if (machine != null) {
                header = machine.getBlockState().getBlock().getName();
                lineCount = populateMachineLines(machine);
            }
        } else if (hit instanceof EntityHitResult entityHit) {
            Entity target = entityHit.getEntity();
            if (target instanceof ModularVehicleEntity vehicle) {
                header = vehicle.getDisplayName();
                lineCount = populateVehicleLines(vehicle);
            } else if (target instanceof ModularRocketFlightEntity rocket) {
                header = rocket.getDisplayName();
                lineCount = populateRocketLines(rocket);
            }
        }

        if (header == null || lineCount <= 0) {
            return;
        }

        Font font = mc.font;
        int maxW = Math.round(font.width(header) * 0.80F);
        for (int i = 0; i < lineCount; i++) {
            int lw = Math.round(font.width(CACHED_LINES[i]) * 0.72F);
            if (lw > maxW) {
                maxW = lw;
            }
        }
        int boxW = Math.max(96, maxW + 14);
        int boxH = 16 + lineCount * 10 + 4;
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        int x = screenW / 2 + 12;
        int y = screenH / 2 - boxH / 2;
        if (x + boxW > screenW - 6) {
            x = screenW / 2 - 12 - boxW;
        }

        graphics.fill(x, y, x + boxW, y + boxH, 0xCC070C14);
        GCGuiTheme.drawOutline(graphics, x, y, boxW, boxH, 0xAA38D9F5);
        graphics.fill(x + 1, y + 1, x + 3, y + boxH - 1, GCGuiTheme.CYAN);

        GCGuiTheme.drawScaledText(graphics, font, header, x + 6, y + 4, GCGuiTheme.CYAN, 0.80F, 0, boxW - 10);
        graphics.fill(x + 6, y + 13, x + boxW - 4, y + 14, 0x3338D9F5);

        int ly = y + 17;
        for (int i = 0; i < lineCount; i++) {
            GCGuiTheme.drawScaledText(graphics, font, CACHED_LINES[i], x + 6, ly, LINE_COLOR[i], 0.72F, 0, boxW - 10);
            ly += 10;
        }
    }

    private static int populateMachineLines(@NotNull MachineBlockEntity machine) {
        BlockPos pos = machine.getBlockPos();
        SensorMachineTelemetrySyncPayload sync = (latestMachineSync != null && latestMachineSync.pos().equals(pos))
                ? latestMachineSync
                : null;
        GCModDifficulty diff = ClientDifficultyState.getCurrentDifficulty();

        int installed = 0;
        int avgInt = 100;
        int minInt = 100;
        int cellCount = 0;
        boolean hasMaint = false;
        if (machine instanceof MachineMaintenanceHost host && host.gc$getMaintenanceSpec() != null) {
            hasMaint = true;
            byte[] cells = host.gc$getClientVisualCells();
            cellCount = cells.length;
            if (cellCount > 0) {
                int sum = 0;
                for (byte c : cells) {
                    if (c >= 0) {
                        installed++;
                        sum += c;
                        if (c < minInt) minInt = c;
                    }
                }
                avgInt = installed > 0 ? Math.round((float) sum / (float) installed) : 0;
            }
        }

        long hash = pos.asLong() * 31L
                ^ (sync != null ? (sync.energy() * 17L ^ sync.energyCap() * 13L ^ sync.fluidAmt() * 7L ^ sync.fluidCap() * 3L ^ (sync.active() ? 1L : 0L)) : 991L)
                ^ ((long) diff.ordinal() << 40)
                ^ ((long) installed << 44)
                ^ ((long) avgInt << 50)
                ^ ((long) minInt << 57);
        if (hash == lastCacheHash) {
            return cachedLineCount;
        }
        lastCacheHash = hash;

        int n = 0;
        if (sync != null) {
            if (sync.energyCap() > 0L) {
                int pct = (int) Math.round((double) sync.energy() * 100.0D / (double) sync.energyCap());
                CACHED_LINES[n] = Component.literal(String.format(Locale.ROOT, "PWR: %,d / %,d gJ (%d%%)", sync.energy(), sync.energyCap(), pct));
                LINE_COLOR[n] = pct < 15 ? GCGuiTheme.CORAL : (pct < 40 ? GCGuiTheme.AMBER : GCGuiTheme.EMERALD);
                n++;
            }
            if (sync.fluidCap() > 0L && n < MAX_LINES) {
                CACHED_LINES[n] = Component.literal(String.format(Locale.ROOT, "FLUID: %,d / %,d mB", sync.fluidAmt() / 81L, sync.fluidCap() / 81L));
                LINE_COLOR[n] = GCGuiTheme.CYAN;
                n++;
            }
            if (n < MAX_LINES) {
                CACHED_LINES[n] = Component.literal(sync.active() ? "STATE: ACTIVE" : "STATE: IDLE");
                LINE_COLOR[n] = sync.active() ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED;
                n++;
            }
        } else {
            CACHED_LINES[n] = LABEL_SYNCING;
            LINE_COLOR[n] = GCGuiTheme.TEXT_MUTED;
            n++;
        }

        if (hasMaint && n < MAX_LINES) {
            if (diff == GCModDifficulty.EASY) {
                CACHED_LINES[n] = LABEL_MAINT_EASY;
                LINE_COLOR[n] = GCGuiTheme.EMERALD;
                n++;
            } else if (cellCount > 0) {
                WearState ws = installed == 0 ? WearState.CRITICAL : WearState.fromIntegrity(minInt);
                CACHED_LINES[n] = Component.literal(String.format(Locale.ROOT, "PARTS: %d/%d  INT: %d%%", installed, cellCount, avgInt));
                LINE_COLOR[n] = ws.argbColor();
                n++;
            }
        }
        cachedLineCount = n;
        return n;
    }

    private static int populateVehicleLines(@NotNull ModularVehicleEntity vehicle) {
        VehicleConfiguration cfg = vehicle.getConfiguration();
        long energy = cfg.storedEnergy();
        boolean sealed = vehicle.isPressurizedCabin();
        int parts = cfg.installedParts().size();
        float minInt = 100.0F;
        for (String hp : cfg.installedParts().keySet()) {
            float v = cfg.getPartIntegrity(hp);
            if (v < minInt) minInt = v;
        }
        int minIntRounded = Math.round(minInt);
        long hash = 0x564548L ^ ((long) vehicle.getId() << 32) ^ (energy * 19L) ^ (sealed ? 1L : 0L) ^ ((long) parts << 16) ^ ((long) minIntRounded << 24);
        if (hash == lastCacheHash) {
            return cachedLineCount;
        }
        lastCacheHash = hash;

        int n = 0;
        CACHED_LINES[n] = Component.literal(String.format(Locale.ROOT, "BAT: %,d gJ  %s", energy, sealed ? "[SEALED]" : "[OPEN]"));
        LINE_COLOR[n] = sealed ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER;
        n++;

        WearState ws = WearState.fromIntegrity(minInt);
        CACHED_LINES[n] = Component.literal(String.format(Locale.ROOT, "PARTS: %d  MIN INT: %d%%", parts, minIntRounded));
        LINE_COLOR[n] = ws.argbColor();
        n++;
        cachedLineCount = n;
        return n;
    }

    private static int populateRocketLines(@NotNull ModularRocketFlightEntity rocket) {
        int phaseOrd = rocket.getFlightPhase().ordinal();
        boolean gearDown = rocket.isLandingGearDeployed();
        boolean autoOn = rocket.isAutopilotEnabled();
        long hash = 0x524F43L ^ ((long) rocket.getId() << 32) ^ ((long) phaseOrd << 8) ^ (gearDown ? 1L : 0L) ^ (autoOn ? 2L : 0L);
        if (hash == lastCacheHash) {
            return cachedLineCount;
        }
        lastCacheHash = hash;

        int n = 0;
        CACHED_LINES[n] = Component.literal("PHASE: " + rocket.getFlightPhase().name());
        LINE_COLOR[n] = GCGuiTheme.CYAN;
        n++;

        CACHED_LINES[n] = Component.literal("GEAR: " + (gearDown ? "DOWN" : "UP") + "  AUTO: " + (autoOn ? "ON" : "MAN"));
        LINE_COLOR[n] = gearDown ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER;
        n++;
        cachedLineCount = n;
        return n;
    }
}
