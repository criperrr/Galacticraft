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

import dev.galacticraft.api.APIConstants;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

/**
 * Phased Fabric events published by Galacticraft's persistent room atmosphere engine.
 */
@ApiStatus.Experimental
public final class AtmosphereEvents {
    public static final ResourceLocation PHASE_EARLY = APIConstants.id("early");
    public static final ResourceLocation PHASE_LATE = APIConstants.id("late");

    private AtmosphereEvents() {
    }

    @FunctionalInterface
    public interface RoomStateChanged {
        void onStateChanged(@NotNull ServerLevel level, @NotNull RoomSnapshot room, @NotNull AtmosphereState previousState);
    }

    @FunctionalInterface
    public interface RoomBreached {
        void onRoomBreached(@NotNull ServerLevel level, @NotNull RoomSnapshot room, @NotNull BlockPos breachPos);
    }

    @FunctionalInterface
    public interface RoomMerged {
        void onRoomMerged(@NotNull ServerLevel level, int primaryRoomId, int absorbedRoomId);
    }

    @FunctionalInterface
    public interface RoomSplit {
        void onRoomSplit(@NotNull ServerLevel level, int originalRoomId, int newRoomId);
    }

    @FunctionalInterface
    public interface BulkheadClosing {
        /**
         * Invoked before an automated bulkhead door closes in response to a room leak.
         * Returning {@link TriState#FALSE} cancels the automatic closure.
         */
        @NotNull TriState onBulkheadClosing(@NotNull ServerLevel level, @NotNull BlockPos bulkheadPos, @NotNull RoomSnapshot triggeringRoom);
    }

    public static final Event<RoomStateChanged> ROOM_STATE_CHANGED = EventFactory.createWithPhases(
            RoomStateChanged.class,
            listeners -> (level, room, previous) -> {
                for (RoomStateChanged listener : listeners) {
                    listener.onStateChanged(level, room, previous);
                }
            },
            PHASE_EARLY, Event.DEFAULT_PHASE, PHASE_LATE
    );

    public static final Event<RoomBreached> ROOM_BREACHED = EventFactory.createWithPhases(
            RoomBreached.class,
            listeners -> (level, room, breachPos) -> {
                for (RoomBreached listener : listeners) {
                    listener.onRoomBreached(level, room, breachPos);
                }
            },
            PHASE_EARLY, Event.DEFAULT_PHASE, PHASE_LATE
    );

    public static final Event<RoomMerged> ROOM_MERGED = EventFactory.createWithPhases(
            RoomMerged.class,
            listeners -> (level, primaryId, absorbedId) -> {
                for (RoomMerged listener : listeners) {
                    listener.onRoomMerged(level, primaryId, absorbedId);
                }
            },
            PHASE_EARLY, Event.DEFAULT_PHASE, PHASE_LATE
    );

    public static final Event<RoomSplit> ROOM_SPLIT = EventFactory.createWithPhases(
            RoomSplit.class,
            listeners -> (level, originalId, newId) -> {
                for (RoomSplit listener : listeners) {
                    listener.onRoomSplit(level, originalId, newId);
                }
            },
            PHASE_EARLY, Event.DEFAULT_PHASE, PHASE_LATE
    );

    public static final Event<BulkheadClosing> BULKHEAD_CLOSING = EventFactory.createWithPhases(
            BulkheadClosing.class,
            listeners -> (level, pos, room) -> {
                for (BulkheadClosing listener : listeners) {
                    TriState result = listener.onBulkheadClosing(level, pos, room);
                    if (result != TriState.DEFAULT) {
                        return result;
                    }
                }
                return TriState.DEFAULT;
            },
            PHASE_EARLY, Event.DEFAULT_PHASE, PHASE_LATE
    );
}
