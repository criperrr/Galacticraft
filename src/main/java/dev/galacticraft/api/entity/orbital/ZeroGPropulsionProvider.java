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

package dev.galacticraft.api.entity.orbital;

import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Extension point for zero-gravity EVA locomotion systems such as magnetic boots,
 * RCS thruster packs, grappling hooks, and future EVA equipment.
 */
public interface ZeroGPropulsionProvider {
    List<ZeroGPropulsionProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    static void register(ZeroGPropulsionProvider provider) {
        if (provider != null && !PROVIDERS.contains(provider)) {
            PROVIDERS.add(provider);
        }
    }

    static void unregister(ZeroGPropulsionProvider provider) {
        PROVIDERS.remove(provider);
    }

    /**
     * Returns whether this provider grants active propulsion in open vacuum outside a station.
     */
    default boolean canPropelInOpenVacuum(Player player) {
        return false;
    }

    /**
     * Returns whether the player is magnetically anchored to a structural metal surface.
     */
    default boolean isMagneticallyAnchored(Player player) {
        return false;
    }

    /**
     * Returns whether the player currently has an active tether or grappling line.
     */
    default boolean hasActiveTether(Player player) {
        return false;
    }

    static boolean canAnyPropelInOpenVacuum(Player player) {
        for (int i = 0, size = PROVIDERS.size(); i < size; i++) {
            if (PROVIDERS.get(i).canPropelInOpenVacuum(player)) {
                return true;
            }
        }
        return false;
    }

    static boolean isAnyMagneticallyAnchored(Player player) {
        for (int i = 0, size = PROVIDERS.size(); i < size; i++) {
            if (PROVIDERS.get(i).isMagneticallyAnchored(player)) {
                return true;
            }
        }
        return false;
    }

    static boolean hasAnyActiveTether(Player player) {
        for (int i = 0, size = PROVIDERS.size(); i < size; i++) {
            if (PROVIDERS.get(i).hasActiveTether(player)) {
                return true;
            }
        }
        return false;
    }
}
