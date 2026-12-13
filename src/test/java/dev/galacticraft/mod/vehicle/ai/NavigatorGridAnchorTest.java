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

package dev.galacticraft.mod.vehicle.ai;

import dev.galacticraft.mod.content.vehicle.ai.RotorcraftNavigator3D;
import dev.galacticraft.mod.gravity.GravityFieldEntry;
import dev.galacticraft.mod.telemetry.GCPerformanceTracker;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigatorGridAnchorTest {
    @Test
    void coarseGrid3DAnchorsOnStartWhenHeadingWestOver192Blocks() {
        int startX = 100;
        int goalX = -220; // 320 blocks West (> 48 * 4 = 192)
        int cellSize = 4;
        int pad = 12;

        int[] bounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                startX, goalX, pad, pad, cellSize, RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_XZ
        );
        int origin = bounds[0];
        int size = bounds[1];

        assertEquals(RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_XZ, size);
        int maxWorldCovered = origin + (size - 1) * cellSize;
        assertTrue(startX >= origin && startX <= maxWorldCovered,
                "Start X=" + startX + " must remain inside anchored West grid [" + origin + ", " + maxWorldCovered + "]");
        assertTrue(origin < startX - 150,
                "Grid must extend West toward goalX=" + goalX + " (origin=" + origin + ")");
    }

    @Test
    void coarseGrid3DAnchorsOnStartWhenHeadingNorthOrDownOverMaxSpan() {
        int startZ = 400;
        int goalZ = 80; // 320 blocks North
        int[] zBounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                startZ, goalZ, 12, 12, 4, RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_XZ
        );
        assertEquals(RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_XZ, zBounds[1]);
        int maxZ = zBounds[0] + (zBounds[1] - 1) * 4;
        assertTrue(startZ >= zBounds[0] && startZ <= maxZ,
                "Start Z must stay inside North-anchored grid");
        assertTrue(zBounds[0] < startZ - 150,
                "Grid must extend North toward goalZ");

        int startY = 200;
        int goalY = 20; // 180 blocks Down (> 24 * 4 = 96)
        int[] yBounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                startY, goalY, 8, 16, 4, RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_Y
        );
        assertEquals(RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_Y, yBounds[1]);
        int maxY = yBounds[0] + (yBounds[1] - 1) * 4;
        assertTrue(startY >= yBounds[0] && startY <= maxY,
                "Start Y must stay inside Down-anchored grid");
        assertTrue(yBounds[0] < startY - 60,
                "Grid must extend downward toward goalY");
    }

    @Test
    void coarseGrid3DIncludesBothStartAndGoalWhenWithinSpan() {
        int[] bounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                10, -40, 12, 12, 4, RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_XZ
        );
        int origin = bounds[0];
        int maxCovered = origin + (bounds[1] - 1) * 4 + 3;
        assertTrue(10 >= origin && 10 <= maxCovered);
        assertTrue(-40 >= origin && -40 <= maxCovered);
    }

    @Test
    void coarseGrid3DClampsOversizedPaddingSoStartRemainsInsideWindow() {
        int cellSize = 4;
        int maxCells = RotorcraftNavigator3D.CoarseGrid3D.MAX_SIZE_Y; // span = 92
        int startY = 80;
        int goalY = -100; // descending far past span
        int oversizedPadAbove = 180; // > span (92)

        int[] downBounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                startY, goalY, 8, oversizedPadAbove, cellSize, maxCells
        );
        int downMin = downBounds[0];
        int downMax = downMin + (downBounds[1] - 1) * cellSize;
        assertTrue(startY >= downMin && startY <= downMax,
                "Start Y=" + startY + " must remain inside [" + downMin + ", " + downMax + "] even when padMax > span");

        int[] upBounds = RotorcraftNavigator3D.CoarseGrid3D.computeAnchoredAxisBounds(
                startY, 260, 180, 16, cellSize, maxCells
        );
        int upMin = upBounds[0];
        int upMax = upMin + (upBounds[1] - 1) * cellSize;
        assertTrue(startY >= upMin && startY <= upMax,
                "Start Y=" + startY + " must remain inside [" + upMin + ", " + upMax + "] even when padMin > span");
    }

    @Test
    void gravityFieldWorstCaseReachBitSetStaysBelow64KbNetworkLimit() {
        BlockPos origin = new BlockPos(0, 64, 0);
        int r = GravityFieldEntry.MAX_FLOOD_FILL_REACH;
        LongOpenHashSet blocks = new LongOpenHashSet();
        blocks.add(BlockPos.asLong(-r, 64 - r, -r));
        blocks.add(BlockPos.asLong(r, 64 + r, r));
        blocks.add(BlockPos.asLong(0, 64, 0));

        GravityFieldEntry entry = GravityFieldEntry.sealedFloodFill(origin, 1.0F, blocks, false);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        GravityFieldEntry.STREAM_CODEC.encode(buf, entry);
        assertTrue(buf.readableBytes() < 65536,
                "Worst-case Chebyshev reach " + r + " must serialize well below 64 KB (was " + buf.readableBytes() + " bytes)");

        GravityFieldEntry decoded = GravityFieldEntry.STREAM_CODEC.decode(buf);
        assertEquals(entry.origin(), decoded.origin());
        assertEquals(3, decoded.sealedCount());
        assertEquals(1.0F, decoded.sampleGravity(0.5, 64.5, 0.5), 0.001F);
        assertEquals(1.0F, decoded.sampleGravity(-r + 0.5, 64 - r + 0.5, -r + 0.5), 0.001F);
        assertEquals(1.0F, decoded.sampleGravity(r + 0.5, 64 + r + 0.5, r + 0.5), 0.001F);
        assertEquals(0.0F, decoded.sampleGravity(1.5, 64.5, 0.5), 0.001F);
    }

    @Test
    void performanceTrackerIsDisabledByDefaultAndGatesRecording() {
        GCPerformanceTracker.setEnabled(false);
        GCPerformanceTracker.reset();
        assertFalse(GCPerformanceTracker.isEnabled());

        GCPerformanceTracker.recordStage("galacticraft:moon", "noise", 5_000_000L);
        assertFalse(GCPerformanceTracker.buildChatReport().stream().anyMatch(line -> line.contains("galacticraft:moon")));

        try {
            GCPerformanceTracker.setEnabled(true);
            assertTrue(GCPerformanceTracker.isEnabled());
            GCPerformanceTracker.recordStage("galacticraft:moon", "noise", 5_000_000L);
            assertTrue(GCPerformanceTracker.buildChatReport().stream().anyMatch(line -> line.contains("galacticraft:moon")));
        } finally {
            GCPerformanceTracker.setEnabled(false);
            GCPerformanceTracker.reset();
        }
    }
}
