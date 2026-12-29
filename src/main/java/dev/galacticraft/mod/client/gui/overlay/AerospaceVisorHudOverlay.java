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

import dev.galacticraft.mod.attachments.MultiblockLinkManager;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneDefinition;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneMatcher;
import dev.galacticraft.mod.content.block.multiblock.subzone.SubZoneProvider;
import dev.galacticraft.mod.content.item.AerospaceVisorItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Diegetic Create-Goggles-style HUD overlay powered by {@link AerospaceVisorItem}
 * (or auto-integrated into any Space Suit Helmet).
 *
 * <p>Displays installed part/mode, progress, energy, temperature, and exact right-click action
 * for the aimed 3D sub-zone with zero per-frame heap allocations on steady state.
 */
@Environment(EnvType.CLIENT)
public final class AerospaceVisorHudOverlay {
    private static final int BG_COLOR = 0xD819202B;
    private static final int BORDER_OUTER = 0xFF0E131A;
    private static final int BORDER_INNER = 0xFF475569;
    private static final int ACCENT_CYAN = 0xFF2DC7E6;
    private static final int ACCENT_AMBER = 0xFFE6A622;
    private static final int ACCENT_EMERALD = 0xFF38B86D;
    private static final int TEXT_LIGHT = 0xFFE8EEF5;
    private static final int TEXT_MUTED = 0xFFA2B0C2;

    private static final Component[] CACHED_LINES = new Component[5];
    private static final int[] CACHED_COLORS = new int[5];
    private static int cachedCount = 0;
    private static int cachedWidth = 0;
    private static long lastSignature = Long.MIN_VALUE;

    private AerospaceVisorHudOverlay() {
    }

    public static void reset() {
        cachedCount = 0;
        cachedWidth = 0;
        lastSignature = Long.MIN_VALUE;
    }

    /**
     * Resolves a {@link SubZoneProvider} at {@code pos} (directly or via {@link MultiblockLinkManager}).
     */
    public static @Nullable SubZoneProvider resolveProvider(@NotNull Level level, @NotNull BlockPos pos) {
        BlockEntity direct = level.getBlockEntity(pos);
        if (direct instanceof SubZoneProvider provider) {
            return provider;
        }
        BlockPos masterPos = MultiblockLinkManager.getMasterPos(level, pos);
        if (masterPos != null && level.getBlockEntity(masterPos) instanceof SubZoneProvider provider) {
            return provider;
        }
        return null;
    }

    public static boolean isAimingAtSubZoneProvider(@NotNull Minecraft mc) {
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        return resolveProvider(mc.level, bhr.getBlockPos()) != null;
    }

    public static void render(@NotNull GuiGraphics graphics, @NotNull DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        Level level = mc.level;
        if (player == null || level == null || mc.screen != null || mc.options.hideGui) {
            return;
        }
        if (!AerospaceVisorItem.isActive(player)) {
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) {
            return;
        }

        SubZoneProvider provider = resolveProvider(level, bhr.getBlockPos());
        if (provider == null) {
            return;
        }

        SubZoneDefinition aimedZone = SubZoneMatcher.matchPlayer(
                player, provider.getSubZoneOrigin(), provider.getSubZoneFacing(), bhr, provider.getSubZones());
        SubZoneProvider.VisorTelemetry telemetry = provider.getVisorTelemetry(aimedZone);

        long sig = computeSignature(telemetry);
        Font font = mc.font;
        if (sig != lastSignature || cachedCount == 0) {
            rebuildLines(font, telemetry);
            lastSignature = sig;
        }

        if (cachedCount == 0) {
            return;
        }

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();
        int padX = 7;
        int padY = 5;
        int lineH = 10;
        int boxW = Math.min(210, cachedWidth + padX * 2 + 4);
        int boxH = padY * 2 + cachedCount * lineH;

        int x = screenW / 2 + 12;
        int y = screenH / 2 - boxH / 2;
        if (x + boxW > screenW - 6) {
            x = screenW / 2 - boxW - 12;
        }
        if (y < 6) {
            y = 6;
        } else if (y + boxH > screenH - 6) {
            y = screenH - boxH - 6;
        }

        // Crisp industrial/aerospace diegetic frame (9-slice pixel aesthetic)
        graphics.fill(x - 1, y - 1, x + boxW + 1, y + boxH + 1, BORDER_OUTER);
        graphics.fill(x, y, x + boxW, y + boxH, BG_COLOR);
        graphics.fill(x, y, x + boxW, y + 1, BORDER_INNER);
        graphics.fill(x, y + boxH - 1, x + boxW, y + boxH, BORDER_INNER);
        graphics.fill(x, y, x + 2, y + boxH, telemetry.assembling() ? ACCENT_AMBER : (telemetry.active() ? ACCENT_EMERALD : ACCENT_CYAN));

        for (int i = 0; i < cachedCount; i++) {
            graphics.drawString(font, CACHED_LINES[i], x + padX, y + padY + i * lineH, CACHED_COLORS[i], false);
        }
    }

    private static long computeSignature(@NotNull SubZoneProvider.VisorTelemetry t) {
        long h = t.machineNameKey().hashCode();
        h = h * 31L + (t.active() ? 1 : 0);
        h = h * 31L + (t.assembling() ? 1 : 0);
        h = h * 31L + t.progressPercent();
        h = h * 31L + (t.energyStored() / 100L);
        h = h * 31L + t.temperatureK();
        h = h * 31L + t.summaryLine().hashCode();
        h = h * 31L + t.modeLine().hashCode();
        h = h * 31L + (t.aimedZoneLabelKey() != null ? t.aimedZoneLabelKey().hashCode() : 0);
        return h;
    }

    private static void rebuildLines(@NotNull Font font, @NotNull SubZoneProvider.VisorTelemetry t) {
        int idx = 0;
        CACHED_LINES[idx] = Component.translatable(t.machineNameKey());
        CACHED_COLORS[idx++] = TEXT_LIGHT;

        if (!t.summaryLine().isEmpty()) {
            CACHED_LINES[idx] = Component.literal(t.summaryLine());
            CACHED_COLORS[idx++] = ACCENT_AMBER;
        }

        String energyStr = formatEnergy(t.energyStored()) + "/" + formatEnergy(t.energyCapacity()) + " TRE";
        String statLine = t.assembling()
                ? ("ASSEMBLY " + t.progressPercent() + "%")
                : (t.progressPercent() + "%  |  " + t.temperatureK() + " K  |  " + energyStr);
        CACHED_LINES[idx] = Component.literal(statLine);
        CACHED_COLORS[idx++] = t.active() ? ACCENT_EMERALD : TEXT_MUTED;

        if (!t.modeLine().isEmpty()) {
            CACHED_LINES[idx] = Component.literal(t.modeLine());
            CACHED_COLORS[idx++] = TEXT_MUTED;
        }

        if (t.aimedZoneLabelKey() != null && t.aimedActionHintKey() != null) {
            CACHED_LINES[idx] = Component.literal("[")
                    .append(Component.translatable(t.aimedZoneLabelKey()))
                    .append("] ")
                    .append(Component.translatable(t.aimedActionHintKey()));
            CACHED_COLORS[idx++] = ACCENT_CYAN;
        }

        cachedCount = idx;
        int maxW = 0;
        for (int i = 0; i < cachedCount; i++) {
            maxW = Math.max(maxW, font.width(CACHED_LINES[i]));
        }
        cachedWidth = maxW;
    }

    private static String formatEnergy(long value) {
        if (value >= 1_000_000L) {
            return String.format("%.1fM", value / 1_000_000.0);
        }
        if (value >= 1_000L) {
            return String.format("%.1fk", value / 1_000.0);
        }
        return Long.toString(value);
    }
}
