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

package dev.galacticraft.api;

import org.jetbrains.annotations.NotNull;

/**
 * Semantic versioning entry point for the public Galacticraft 5 API surface.
 * Addons compiled against {@code dev.galacticraft.api} can inspect these constants
 * to verify runtime contract compatibility.
 */
public final class GalacticraftApi {
    /** Major API version incremented only on breaking public contract changes. */
    public static final int MAJOR = 5;

    /** Minor API version incremented when backward-compatible contracts are added. */
    public static final int MINOR = 0;

    /** Patch API version incremented on bug fixes without signature changes. */
    public static final int PATCH = 0;

    /** Full semantic version string of the Galacticraft 5 public API. */
    public static final @NotNull String VERSION = MAJOR + "." + MINOR + "." + PATCH + "-alpha.1";

    private GalacticraftApi() {
    }

    /**
     * Returns whether this runtime API is compatible with the requested minimum
     * major and minor version pair (same major version and minor at least {@code minMinor}).
     *
     * @param requiredMajor expected major API version
     * @param minMinor minimum required minor API version
     * @return {@code true} if compatible, {@code false} otherwise
     */
    public static boolean isCompatible(int requiredMajor, int minMinor) {
        return MAJOR == requiredMajor && MINOR >= minMinor;
    }
}
