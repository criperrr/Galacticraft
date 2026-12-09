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

package dev.galacticraft.mod.wear;

import dev.galacticraft.api.wear.WearState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Compact menu-synced snapshot of a machine's replaceable internal components,
 * transferred automatically via MachineLib's {@code MenuData} delta sync while a machine GUI is open.
 */
public record MachineMaintenanceSnapshot(
        boolean supported,
        boolean hardcoreLayout,
        boolean wearDisabled,
        int gridCols,
        int gridRows,
        int efficiencyPct,
        @NotNull List<SlotSnapshot> slots
) {
    public static final MachineMaintenanceSnapshot EMPTY = new MachineMaintenanceSnapshot(
            false, false, false, 1, 1, 100, List.of()
    );

    public record SlotSnapshot(
            @NotNull ResourceLocation expectedItemId,
            boolean installed,
            @NotNull ResourceLocation installedItemId,
            int integrityPct,
            byte wearStateId
    ) {
        public @NotNull WearState wearState() {
            return WearState.byId(this.wearStateId);
        }

        public static final StreamCodec<ByteBuf, SlotSnapshot> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, SlotSnapshot::expectedItemId,
                ByteBufCodecs.BOOL, SlotSnapshot::installed,
                ResourceLocation.STREAM_CODEC, SlotSnapshot::installedItemId,
                ByteBufCodecs.VAR_INT, SlotSnapshot::integrityPct,
                ByteBufCodecs.BYTE, SlotSnapshot::wearStateId,
                SlotSnapshot::new
        );
    }

    public boolean hasAttentionNeeded() {
        if (!this.supported || this.wearDisabled) {
            return false;
        }
        for (int i = 0; i < this.slots.size(); i++) {
            SlotSnapshot s = this.slots.get(i);
            if (!s.installed() || s.wearState() != WearState.NOMINAL) {
                return true;
            }
        }
        return false;
    }

    /**
     * {@return the average integrity percentage {@code [0..100]} across all component slots (empty slots count as {@code 0%})}
     */
    public int averageIntegrityPct() {
        if (this.slots.isEmpty()) {
            return 100;
        }
        int sum = 0;
        for (int i = 0; i < this.slots.size(); i++) {
            SlotSnapshot s = this.slots.get(i);
            if (s.installed()) {
                sum += s.integrityPct();
            }
        }
        return Math.round(sum / (float) this.slots.size());
    }

    public int installedCount() {
        int count = 0;
        for (int i = 0; i < this.slots.size(); i++) {
            if (this.slots.get(i).installed()) {
                count++;
            }
        }
        return count;
    }

    public static final StreamCodec<ByteBuf, MachineMaintenanceSnapshot> STREAM_CODEC = StreamCodec.of(
            (buf, snap) -> {
                ByteBufCodecs.BOOL.encode(buf, snap.supported);
                ByteBufCodecs.BOOL.encode(buf, snap.hardcoreLayout);
                ByteBufCodecs.BOOL.encode(buf, snap.wearDisabled);
                ByteBufCodecs.VAR_INT.encode(buf, snap.gridCols);
                ByteBufCodecs.VAR_INT.encode(buf, snap.gridRows);
                ByteBufCodecs.VAR_INT.encode(buf, snap.efficiencyPct);
                ByteBufCodecs.VAR_INT.encode(buf, snap.slots.size());
                for (SlotSnapshot slot : snap.slots) {
                    SlotSnapshot.STREAM_CODEC.encode(buf, slot);
                }
            },
            buf -> {
                boolean supported = ByteBufCodecs.BOOL.decode(buf);
                boolean hardcore = ByteBufCodecs.BOOL.decode(buf);
                boolean wearDisabled = ByteBufCodecs.BOOL.decode(buf);
                int cols = ByteBufCodecs.VAR_INT.decode(buf);
                int rows = ByteBufCodecs.VAR_INT.decode(buf);
                int eff = ByteBufCodecs.VAR_INT.decode(buf);
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                List<SlotSnapshot> list = count > 0 ? new ArrayList<>(count) : List.of();
                for (int i = 0; i < count; i++) {
                    list.add(SlotSnapshot.STREAM_CODEC.decode(buf));
                }
                return new MachineMaintenanceSnapshot(supported, hardcore, wearDisabled, cols, rows, eff, list);
            }
    );
}
