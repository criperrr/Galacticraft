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

package dev.galacticraft.api.disaster;

import dev.galacticraft.api.APIConstants;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Native Fabric events for planetary disaster lifecycles and phased block-impact interception.
 */
@ApiStatus.Experimental
public final class DisasterEvents {
    private DisasterEvents() {
    }

    /** Phase executed first for defensive interception systems (Meteor Deflector, shields, point defense). */
    public static final ResourceLocation PHASE_DEFENSE = APIConstants.id("defense");
    /** Phase executed after default listeners for telemetry, logging, and post-impact hooks. */
    public static final ResourceLocation PHASE_POST = APIConstants.id("post");

    /**
     * Phased event fired before a disaster or falling meteor damages a block.
     * Returning {@link InteractionResult#FAIL} intercepts and cancels the impact cleanly.
     */
    public static final Event<BlockImpact> BLOCK_IMPACT = EventFactory.createWithPhases(
            BlockImpact.class,
            listeners -> (level, pos, disasterId, impactKind, severityScale) -> {
                for (BlockImpact listener : listeners) {
                    InteractionResult result = listener.onBlockImpact(level, pos, disasterId, impactKind, severityScale);
                    if (result != InteractionResult.PASS) {
                        return result;
                    }
                }
                return InteractionResult.PASS;
            },
            PHASE_DEFENSE,
            Event.DEFAULT_PHASE,
            PHASE_POST
    );

    public static final Event<Lifecycle> DISASTER_WARNING = EventFactory.createArrayBacked(
            Lifecycle.class,
            listeners -> (level, snapshot) -> {
                for (Lifecycle listener : listeners) {
                    listener.onDisasterEvent(level, snapshot);
                }
            }
    );

    public static final Event<Lifecycle> DISASTER_START = EventFactory.createArrayBacked(
            Lifecycle.class,
            listeners -> (level, snapshot) -> {
                for (Lifecycle listener : listeners) {
                    listener.onDisasterEvent(level, snapshot);
                }
            }
    );

    public static final Event<Lifecycle> DISASTER_END = EventFactory.createArrayBacked(
            Lifecycle.class,
            listeners -> (level, snapshot) -> {
                for (Lifecycle listener : listeners) {
                    listener.onDisasterEvent(level, snapshot);
                }
            }
    );

    public static final Event<VirtualImpact> VIRTUAL_IMPACT = EventFactory.createArrayBacked(
            VirtualImpact.class,
            listeners -> (level, impact) -> {
                for (VirtualImpact listener : listeners) {
                    listener.onVirtualImpact(level, impact);
                }
            }
    );

    @FunctionalInterface
    public interface BlockImpact {
        @NotNull InteractionResult onBlockImpact(
                @NotNull ServerLevel level,
                @NotNull BlockPos pos,
                @NotNull ResourceLocation disasterId,
                @NotNull String impactKind,
                float severityScale
        );
    }

    @FunctionalInterface
    public interface Lifecycle {
        void onDisasterEvent(@NotNull ServerLevel level, @NotNull DisasterSnapshot snapshot);
    }

    @FunctionalInterface
    public interface VirtualImpact {
        void onVirtualImpact(@NotNull ServerLevel level, @NotNull VirtualDisasterImpact impact);
    }
}
