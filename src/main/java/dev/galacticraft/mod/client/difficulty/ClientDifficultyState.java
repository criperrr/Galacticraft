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

package dev.galacticraft.mod.client.difficulty;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.client.gui.screen.ingame.DifficultySelectionScreen;
import dev.galacticraft.mod.network.s2c.SyncDifficultyPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.NotNull;

/**
 * Client-side holder for the active world {@link GCModDifficulty} and deferred
 * first-join opening of {@link DifficultySelectionScreen} once {@code mc.screen == null}.
 */
@Environment(EnvType.CLIENT)
public final class ClientDifficultyState {
    private static GCModDifficulty currentDifficulty = GCModDifficulty.NORMAL;
    private static boolean chosen = true;
    private static boolean canConfigure = false;
    private static boolean pendingOpen = false;

    private ClientDifficultyState() {
    }

    public static void onSync(@NotNull SyncDifficultyPayload payload) {
        currentDifficulty = payload.difficulty();
        chosen = payload.chosen();
        canConfigure = payload.canConfigure();
        if (!chosen && canConfigure && Galacticraft.CONFIG.showDifficultyPromptOnNewWorld()) {
            pendingOpen = true;
        } else if (chosen) {
            pendingOpen = false;
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof DifficultySelectionScreen) {
                mc.setScreen(null);
            }
        }
    }

    public static void clientTick(@NotNull Minecraft mc) {
        if (!pendingOpen) {
            return;
        }
        if (mc.level != null && mc.player != null && mc.screen == null) {
            pendingOpen = false;
            mc.setScreen(new DifficultySelectionScreen(currentDifficulty, false));
        }
    }

    public static void reset() {
        currentDifficulty = GCModDifficulty.NORMAL;
        chosen = true;
        canConfigure = false;
        pendingOpen = false;
    }

    public static @NotNull GCModDifficulty getCurrentDifficulty() {
        return currentDifficulty;
    }

    public static boolean isChosen() {
        return chosen;
    }

    public static boolean canConfigure() {
        return canConfigure;
    }
}
