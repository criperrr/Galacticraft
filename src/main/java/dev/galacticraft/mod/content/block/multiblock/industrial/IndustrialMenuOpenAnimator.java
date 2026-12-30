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

package dev.galacticraft.mod.content.block.multiblock.industrial;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Leak-proof server viewer tracker and tick-rate-locked client open/close interpolator shared by
 * Phase 2A industrial machines (Autoclave hatch, Arc Furnace blast visor, VIM vacuum interlock,
 * Leaching sampling lid, Desorber hopper cover, Rolling Press safety guard).
 */
public final class IndustrialMenuOpenAnimator {
    /** BlockEvent ID used to immediately push live viewer counts to tracking clients. */
    public static final int BLOCK_EVENT_VIEWER_COUNT = 17;

    /** Implemented by the 6 industrial machine menus so the server watchdog can prune stale viewers safely. */
    public interface BoundMenu {
        boolean isBoundTo(@NotNull net.minecraft.core.BlockPos pos);
    }

    private final Set<UUID> openViewers = new HashSet<>();

    private int clientViewerCount = 0;
    private float prevOpenProgress = 0.0F;
    private float openProgress = 0.0F;
    private long lastStepTick = Long.MIN_VALUE;
    private boolean pendingOpenBurst = false;

    /**
     * Registers a player opening this machine's menu on the server.
     *
     * @return {@code true} if the viewer set changed
     */
    public boolean addViewer(@NotNull UUID playerId) {
        return this.openViewers.add(playerId);
    }

    /**
     * Unregisters a player closing this machine's menu on the server.
     *
     * @return {@code true} if the viewer set changed
     */
    public boolean removeViewer(@NotNull UUID playerId) {
        return this.openViewers.remove(playerId);
    }

    /**
     * Periodically prunes disconnected players or stale menu references so hatches/visors can never
     * stay stuck open after an abnormal disconnect or mod screen override.
     *
     * @return {@code true} if one or more stale viewers were removed
     */
    public boolean pruneStaleViewers(@NotNull ServerLevel level, @NotNull Predicate<AbstractContainerMenu> ownsMenu) {
        if (this.openViewers.isEmpty()) {
            return false;
        }
        boolean changed = false;
        var players = level.getServer().getPlayerList();
        Iterator<UUID> it = this.openViewers.iterator();
        while (it.hasNext()) {
            ServerPlayer sp = players.getPlayer(it.next());
            if (sp == null || sp.isRemoved() || !ownsMenu.test(sp.containerMenu)) {
                it.remove();
                changed = true;
            }
        }
        return changed;
    }

    public int getServerViewerCount() {
        return this.openViewers.size();
    }

    public void setClientViewerCount(int count) {
        int clamped = Math.max(0, count);
        if (this.clientViewerCount == 0 && clamped > 0) {
            this.pendingOpenBurst = true;
        }
        this.clientViewerCount = clamped;
    }

    public int getClientViewerCount() {
        return this.clientViewerCount;
    }

    /**
     * Consumes the one-shot client transition flag fired when viewers rise from {@code 0} to {@code > 0}.
     */
    public boolean consumeOpenBurst() {
        if (!this.pendingOpenBurst) {
            return false;
        }
        this.pendingOpenBurst = false;
        return true;
    }

    /**
     * Advances client open/close interpolation strictly once per {@code gameTime} tick
     * (immune to high-FPS speedups and Iris shadow-pass double-rendering).
     */
    public void stepClient(long gameTime) {
        if (gameTime == this.lastStepTick) {
            return;
        }
        this.lastStepTick = gameTime;
        this.prevOpenProgress = this.openProgress;
        float target = this.clientViewerCount > 0 ? 1.0F : 0.0F;
        float rate = target > this.openProgress ? 0.24F : 0.20F;
        float next = Mth.lerp(rate, this.openProgress, target);
        if (Math.abs(next - target) < 0.004F) {
            next = target;
        }
        this.openProgress = next;
    }

    public float getOpenProgress(float partialTick) {
        return Mth.lerp(Mth.clamp(partialTick, 0.0F, 1.0F), this.prevOpenProgress, this.openProgress);
    }

    public float getSmoothOpenProgress(float partialTick) {
        float t = Mth.clamp(this.getOpenProgress(partialTick), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
