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

package dev.galacticraft.api.atmosphere;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Lifecycle state of a pressurized atmospheric room managed by Galacticraft's room registry.
 */
@ApiStatus.Experimental
public enum AtmosphereState implements StringRepresentable {
    /** Room is fully enclosed at nominal pressure and breathable composition. */
    SEALED("sealed"),
    /** Room has an active breach, but active oxygen sealers hold equilibrium pressure above hypoxia. */
    COMPENSATED_LEAK("compensated_leak"),
    /** Room has an active breach and is losing pressure toward hypoxia or vacuum. */
    LEAKING("leaking"),
    /** External non-breathable atmosphere (such as Venus) has contaminated interior air below safe fraction. */
    CONTAMINATED("contaminated"),
    /** Room has lost breathability (pressure below vacuum threshold or exhausted sealers). */
    DEPRESSURIZED("depressurized"),
    /** Breaches are closed and active oxygen sealers are restoring nominal pressure. */
    REPRESSURIZING("repressurizing"),
    /** Simulation is paused because at least one active breach lies in an unloaded chunk. */
    SUSPENDED("suspended");

    private static final AtmosphereState[] VALUES = values();
    private final String serializedName;

    AtmosphereState(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.serializedName;
    }

    /**
     * Returns whether klaxon alarms and HUD breach alerts should be active in this state.
     */
    public boolean isAlarming() {
        return this == COMPENSATED_LEAK || this == LEAKING || this == CONTAMINATED || this == DEPRESSURIZED;
    }

    public static @NotNull AtmosphereState byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return DEPRESSURIZED;
        }
        return VALUES[ordinal];
    }

    public static @NotNull AtmosphereState fromName(String name) {
        if (name != null) {
            for (AtmosphereState state : VALUES) {
                if (state.serializedName.equals(name)) {
                    return state;
                }
            }
        }
        return DEPRESSURIZED;
    }
}
