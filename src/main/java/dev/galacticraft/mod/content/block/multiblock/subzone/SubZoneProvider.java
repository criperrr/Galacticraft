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

package dev.galacticraft.mod.content.block.multiblock.subzone;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Common server-safe contract implemented by machines and multiblock masters that expose
 * physical clickable 3D sub-zones and diegetic Aerospace Visor telemetry.
 */
public interface SubZoneProvider {
    @NotNull BlockPos getSubZoneOrigin();

    @NotNull Direction getSubZoneFacing();

    @NotNull List<SubZoneDefinition> getSubZones();

    /**
     * Handles a direct click on a resolved 3D sub-zone (server and client).
     */
    @NotNull InteractionResult interactSubZone(
            @NotNull Player player,
            @NotNull InteractionHand hand,
            @NotNull SubZoneDefinition zone,
            @NotNull BlockHitResult hit
    );

    /**
     * Builds a lightweight common telemetry snapshot for the Aerospace Visor HUD.
     */
    @NotNull VisorTelemetry getVisorTelemetry(@Nullable SubZoneDefinition aimedZone);

    /**
     * Client-side hook invoked when a {@link dev.galacticraft.mod.network.s2c.SubZoneActionS2CPayload}
     * arrives for this provider's master position.
     */
    default void applyClientSubZoneEvent(@NotNull dev.galacticraft.mod.network.s2c.SubZoneActionS2CPayload payload) {
    }

    record VisorTelemetry(
            @NotNull String machineNameKey,
            boolean active,
            boolean assembling,
            int progressPercent,
            long energyStored,
            long energyCapacity,
            int temperatureK,
            @NotNull String summaryLine,
            @NotNull String modeLine,
            @Nullable String aimedZoneLabelKey,
            @Nullable String aimedActionHintKey
    ) {
    }
}
