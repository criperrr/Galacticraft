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

package dev.galacticraft.api.platform;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Dedicated color-coded lateral perimeter I/O port types automatically exposed along
 * the deck edge of every formed rocket platform.
 */
public enum PlatformIoPortType implements StringRepresentable {
    WATER("water", 0xFF2896F0),
    PROPELLANT("propellant", 0xFFFF8C1A),
    ENERGY("energy", 0xFFF5D020),
    CARGO("cargo", 0xFF2ED45A);

    private final String serializedName;
    private final int argbColor;

    PlatformIoPortType(String serializedName, int argbColor) {
        this.serializedName = serializedName;
        this.argbColor = argbColor;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    public int argbColor() {
        return this.argbColor;
    }

    public int red() {
        return (this.argbColor >>> 16) & 0xFF;
    }

    public int green() {
        return (this.argbColor >>> 8) & 0xFF;
    }

    public int blue() {
        return this.argbColor & 0xFF;
    }
}
