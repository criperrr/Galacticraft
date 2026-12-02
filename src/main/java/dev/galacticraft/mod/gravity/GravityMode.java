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

package dev.galacticraft.mod.gravity;

/**
 * Operating mode for {@code GravityNormalizerBlockEntity}.
 */
public enum GravityMode {
    APPROXIMATE_RADIUS(0, "ui.galacticraft.gravity_normalizer.mode.approximate_radius"),
    SEALED_FLOOD_FILL(1, "ui.galacticraft.gravity_normalizer.mode.sealed_flood_fill");

    private static final GravityMode[] VALUES = values();

    private final byte id;
    private final String translationKey;

    GravityMode(int id, String translationKey) {
        this.id = (byte) id;
        this.translationKey = translationKey;
    }

    public byte id() {
        return this.id;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public GravityMode next() {
        return this == APPROXIMATE_RADIUS ? SEALED_FLOOD_FILL : APPROXIMATE_RADIUS;
    }

    public static GravityMode byId(int id) {
        if (id >= 0 && id < VALUES.length) {
            return VALUES[id];
        }
        return APPROXIMATE_RADIUS;
    }
}
