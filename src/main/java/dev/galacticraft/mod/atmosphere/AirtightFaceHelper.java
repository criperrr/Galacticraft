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

package dev.galacticraft.mod.atmosphere;

import dev.galacticraft.mod.tag.GCBlockTags;
import it.unimi.dsi.fastutil.objects.Reference2ByteOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Per-face airtightness evaluator combining existing {@link GCBlockTags#SEALABLE} /
 * {@link GCBlockTags#UNSEALABLE} tags with exact {@link Block#isFaceFull(VoxelShape, Direction)}
 * geometry checks. Static-shape block states are cached as 6-bit direction masks for O(1)
 * zero-allocation queries during BFS and chunk block-change notifications.
 */
public final class AirtightFaceHelper {
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final byte ALL_FACES_MASK = 0x3F;
    private static final byte NO_FACES_MASK = 0x00;

    private static final Object CACHE_LOCK = new Object();
    private static final Reference2ByteOpenHashMap<BlockState> STATIC_FACE_MASK = new Reference2ByteOpenHashMap<>(1024);
    private static final Set<Block> DYNAMIC_FALLBACK_BLOCKS = Collections.newSetFromMap(new IdentityHashMap<>());

    static {
        STATIC_FACE_MASK.defaultReturnValue((byte) -1);
    }

    private AirtightFaceHelper() {
    }

    /** Clears cached masks when datapack tags reload. */
    public static void clearCache() {
        synchronized (CACHE_LOCK) {
            STATIC_FACE_MASK.clear();
            DYNAMIC_FALLBACK_BLOCKS.clear();
        }
    }

    /**
     * Returns whether air is blocked from passing across the shared face between {@code fromPos}
     * and {@code toPos} in direction {@code dir} (from {@code fromPos} toward {@code toPos}).
     */
    public static boolean isPassageBlocked(
            @NotNull Level level,
            @NotNull BlockPos fromPos,
            @NotNull BlockState fromState,
            @NotNull Direction dir,
            @NotNull BlockPos toPos,
            @NotNull BlockState toState
    ) {
        return isFaceAirtight(level, fromPos, fromState, dir)
                || isFaceAirtight(level, toPos, toState, dir.getOpposite());
    }

    /**
     * Returns whether the given face of {@code state} at {@code pos} is airtight.
     */
    public static boolean isFaceAirtight(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Direction face) {
        int mask = getFaceMask(level, pos, state);
        return (mask & (1 << face.get3DDataValue())) != 0;
    }

    /**
     * Returns whether all 6 faces of {@code state} at {@code pos} are airtight (e.g. full solid cube or sealable block).
     */
    public static boolean isFullyAirtightBlock(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        return (getFaceMask(level, pos, state) & ALL_FACES_MASK) == ALL_FACES_MASK;
    }

    /**
     * Computes effective orifice area for a breach block on {@code inwardFace}:
     * full opening (air or open door) = {@code 1.0F}; partial non-full block (slab/stair/fence) = {@code 0.5F}.
     */
    public static float breachEffectiveArea(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Direction inwardFace) {
        if (state.isAir()) {
            return 1.0F;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) {
            return 1.0F;
        }
        return Block.isFaceFull(shape, inwardFace) ? 0.0F : 0.5F;
    }

    private static int getFaceMask(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (state.isAir()) {
            return NO_FACES_MASK;
        }
        if (state.is(GCBlockTags.SEALABLE)) {
            return ALL_FACES_MASK;
        }
        if (state.is(GCBlockTags.UNSEALABLE)) {
            return NO_FACES_MASK;
        }

        Block block = state.getBlock();
        boolean dynamic = block.hasDynamicShape();
        if (!dynamic) {
            synchronized (CACHE_LOCK) {
                if (!DYNAMIC_FALLBACK_BLOCKS.contains(block)) {
                    byte cached = STATIC_FACE_MASK.getByte(state);
                    if (cached != (byte) -1) {
                        return cached & 0xFF;
                    }
                    try {
                        byte computed = computeStaticMask(state);
                        STATIC_FACE_MASK.put(state, computed);
                        return computed & 0xFF;
                    } catch (RuntimeException ex) {
                        // Some modded or position-dependent blocks query Level in getCollisionShape
                        DYNAMIC_FALLBACK_BLOCKS.add(block);
                    }
                }
            }
        }
        return computeDynamicMask(level, pos, state) & 0xFF;
    }

    private static byte computeStaticMask(@NotNull BlockState state) {
        VoxelShape shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        if (shape.isEmpty()) {
            return NO_FACES_MASK;
        }
        int mask = 0;
        for (Direction dir : DIRECTIONS) {
            if (Block.isFaceFull(shape, dir)) {
                mask |= (1 << dir.get3DDataValue());
            }
        }
        return (byte) mask;
    }

    private static byte computeDynamicMask(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty()) {
            return NO_FACES_MASK;
        }
        int mask = 0;
        for (Direction dir : DIRECTIONS) {
            if (Block.isFaceFull(shape, dir)) {
                mask |= (1 << dir.get3DDataValue());
            }
        }
        return (byte) mask;
    }
}
