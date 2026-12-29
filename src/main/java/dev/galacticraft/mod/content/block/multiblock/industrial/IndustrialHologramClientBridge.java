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

import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

/**
 * Dedicated-server-safe bridge allowing common items ({@code StandardWrenchItem}, {@code AerospaceManualItem})
 * to invoke client-side industrial multiblock hologram actions without importing {@code @Environment(CLIENT)} classes.
 */
public final class IndustrialHologramClientBridge {
    /**
     * Bound in {@code GalacticraftClient}; returns {@code true} if Creative Shift+Wrench consumed the click
     * to send an {@code InstantBuildMultiblockPayload} for an active projected hologram.
     */
    public static volatile Predicate<UseOnContext> ON_WRENCH_USE = ctx -> false;

    /**
     * Bound in {@code GalacticraftClient}; returns {@code true} if right-clicking with the DataPad
     * anchored or stepped an active multiblock hologram in-world.
     */
    public static volatile Predicate<UseOnContext> ON_DATAPAD_USE_ON = ctx -> false;

    private IndustrialHologramClientBridge() {
    }

    public static boolean handleWrenchClient(@NotNull UseOnContext ctx) {
        return ON_WRENCH_USE.test(ctx);
    }

    public static boolean handleDataPadClient(@NotNull UseOnContext ctx) {
        return ON_DATAPAD_USE_ON.test(ctx);
    }
}
