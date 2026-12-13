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

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.BitSet;

/**
 * Immutable snapshot of an active artificial gravity field.
 * Radius and flood-fill volume scale inversely with target gravity strength.
 */
public final class GravityFieldEntry {
    public static final float MIN_GRAVITY = 0.16F;
    public static final float MAX_GRAVITY = 2.00F;
    public static final float DEFAULT_GRAVITY = 1.00F;

    public static final float MIN_RADIUS = 6.00F;
    public static final float MAX_RADIUS = 32.00F;
    public static final float BASE_RADIUS_AT_1G = 16.00F;
    public static final float EDGE_FALLOFF = 2.00F;
    public static final float DEADZONE_CUTOFF = 0.08F;

    public static final int MIN_VOLUME = 512;
    public static final int MAX_VOLUME = 3072;
    public static final double BASE_VOLUME_AT_1G = 1536.0D;
    /** Maximum Chebyshev reach from origin for sealed flood-fill so the serialized BitSet stays strictly below 64 KB. */
    public static final int MAX_FLOOD_FILL_REACH = 32;

    public static final StreamCodec<FriendlyByteBuf, GravityFieldEntry> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public GravityFieldEntry decode(FriendlyByteBuf buf) {
            BlockPos origin = buf.readBlockPos();
            GravityMode mode = GravityMode.byId(buf.readByte());
            float targetGravity = clampGravity(buf.readFloat());
            float activeRadius = buf.readFloat();
            boolean previewVisible = buf.readBoolean();
            if (mode == GravityMode.SEALED_FLOOD_FILL) {
                int minX = buf.readVarInt();
                int minY = buf.readVarInt();
                int minZ = buf.readVarInt();
                int sizeX = Math.max(1, buf.readVarInt());
                int sizeY = Math.max(1, buf.readVarInt());
                int sizeZ = Math.max(1, buf.readVarInt());
                int sealedCount = buf.readVarInt();
                byte[] bytes = buf.readByteArray(65536);
                BitSet mask = BitSet.valueOf(bytes);
                return new GravityFieldEntry(
                        origin,
                        mode,
                        targetGravity,
                        activeRadius,
                        previewVisible,
                        minX,
                        minY,
                        minZ,
                        minX + sizeX - 1,
                        minY + sizeY - 1,
                        minZ + sizeZ - 1,
                        sizeX,
                        sizeY,
                        sizeZ,
                        sealedCount,
                        mask
                );
            }
            return approximateRadius(origin, targetGravity, activeRadius, previewVisible);
        }

        @Override
        public void encode(FriendlyByteBuf buf, GravityFieldEntry entry) {
            buf.writeBlockPos(entry.origin);
            buf.writeByte(entry.mode.id());
            buf.writeFloat(entry.targetGravity);
            buf.writeFloat(entry.activeRadius);
            buf.writeBoolean(entry.previewVisible);
            if (entry.mode == GravityMode.SEALED_FLOOD_FILL) {
                buf.writeVarInt(entry.minX);
                buf.writeVarInt(entry.minY);
                buf.writeVarInt(entry.minZ);
                buf.writeVarInt(entry.sizeX);
                buf.writeVarInt(entry.sizeY);
                buf.writeVarInt(entry.sizeZ);
                buf.writeVarInt(entry.sealedCount);
                byte[] raw = entry.sealedMask != null ? entry.sealedMask.toByteArray() : new byte[0];
                buf.writeByteArray(raw);
            }
        }
    };

    private final BlockPos origin;
    private final GravityMode mode;
    private final float targetGravity;
    private final float activeRadius;
    private final float activeRadiusSqr;
    private final boolean previewVisible;

    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final int sealedCount;
    private final @Nullable BitSet sealedMask;

    private GravityFieldEntry(
            BlockPos origin,
            GravityMode mode,
            float targetGravity,
            float activeRadius,
            boolean previewVisible,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            int sealedCount,
            @Nullable BitSet sealedMask
    ) {
        this.origin = origin.immutable();
        this.mode = mode;
        this.targetGravity = targetGravity;
        this.activeRadius = activeRadius;
        this.activeRadiusSqr = activeRadius * activeRadius;
        this.previewVisible = previewVisible;
        this.minX = minX;
        this.minY = minY;
        this.minZ = minZ;
        this.maxX = maxX;
        this.maxY = maxY;
        this.maxZ = maxZ;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.sealedCount = sealedCount;
        this.sealedMask = sealedMask;
    }

    public static float clampGravity(float targetGravity) {
        if (!Float.isFinite(targetGravity)) {
            return DEFAULT_GRAVITY;
        }
        return Mth.clamp(targetGravity, MIN_GRAVITY, MAX_GRAVITY);
    }

    /**
     * Computes maximum allowed approximate radius inversely proportional to target gravity.
     */
    public static float computeMaxRadius(float targetGravity) {
        float g = clampGravity(targetGravity);
        return Mth.clamp(BASE_RADIUS_AT_1G / g, MIN_RADIUS, MAX_RADIUS);
    }

    /**
     * Computes maximum allowed sealed room volume inversely proportional to target gravity.
     */
    public static int computeMaxVolume(float targetGravity) {
        float g = clampGravity(targetGravity);
        return Mth.clamp((int) Math.floor(BASE_VOLUME_AT_1G / g), MIN_VOLUME, MAX_VOLUME);
    }

    public static GravityFieldEntry approximateRadius(BlockPos origin, float targetGravity, float requestedRadius, boolean previewVisible) {
        float g = clampGravity(targetGravity);
        float maxR = computeMaxRadius(g);
        float r = Mth.clamp(requestedRadius, MIN_RADIUS, maxR);
        int ceilR = Mth.ceil(r);
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();
        return new GravityFieldEntry(
                origin,
                GravityMode.APPROXIMATE_RADIUS,
                g,
                r,
                previewVisible,
                ox - ceilR,
                oy - ceilR,
                oz - ceilR,
                ox + ceilR,
                oy + ceilR,
                oz + ceilR,
                0,
                0,
                0,
                0,
                null
        );
    }

    public static GravityFieldEntry sealedFloodFill(BlockPos origin, float targetGravity, LongOpenHashSet blocks, boolean previewVisible) {
        float g = clampGravity(targetGravity);
        int minX = origin.getX();
        int minY = origin.getY();
        int minZ = origin.getZ();
        int maxX = origin.getX();
        int maxY = origin.getY();
        int maxZ = origin.getZ();

        LongIterator it = blocks.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            int x = BlockPos.getX(packed);
            int y = BlockPos.getY(packed);
            int z = BlockPos.getZ(packed);
            if (x < minX) minX = x;
            if (y < minY) minY = y;
            if (z < minZ) minZ = z;
            if (x > maxX) maxX = x;
            if (y > maxY) maxY = y;
            if (z > maxZ) maxZ = z;
        }

        int sizeX = Math.max(1, maxX - minX + 1);
        int sizeY = Math.max(1, maxY - minY + 1);
        int sizeZ = Math.max(1, maxZ - minZ + 1);
        BitSet mask = new BitSet(sizeX * sizeY * sizeZ);

        it = blocks.iterator();
        while (it.hasNext()) {
            long packed = it.nextLong();
            int rx = BlockPos.getX(packed) - minX;
            int ry = BlockPos.getY(packed) - minY;
            int rz = BlockPos.getZ(packed) - minZ;
            int idx = (ry * sizeZ + rz) * sizeX + rx;
            mask.set(idx);
        }

        return new GravityFieldEntry(
                origin,
                GravityMode.SEALED_FLOOD_FILL,
                g,
                0.0F,
                previewVisible,
                minX,
                minY,
                minZ,
                maxX,
                maxY,
                maxZ,
                sizeX,
                sizeY,
                sizeZ,
                blocks.size(),
                mask
        );
    }

    /**
     * Zero-allocation gravity sampling at world coordinates.
     */
    public float sampleGravity(double x, double y, double z) {
        if (x < this.minX || x > this.maxX + 1.0D
                || y < this.minY || y > this.maxY + 1.0D
                || z < this.minZ || z > this.maxZ + 1.0D) {
            return 0.0F;
        }

        if (this.mode == GravityMode.APPROXIMATE_RADIUS) {
            double dx = x - (this.origin.getX() + 0.5D);
            double dy = y - (this.origin.getY() + 0.5D);
            double dz = z - (this.origin.getZ() + 0.5D);
            double distSqr = dx * dx + dy * dy + dz * dz;
            if (distSqr >= this.activeRadiusSqr) {
                return 0.0F;
            }
            float inner = this.activeRadius - EDGE_FALLOFF;
            if (inner > 0.0F && distSqr <= inner * inner) {
                return this.targetGravity;
            }
            float dist = (float) Math.sqrt(distSqr);
            float t = Mth.clamp(1.0F - (dist - inner) / EDGE_FALLOFF, 0.0F, 1.0F);
            float smooth = t * t * (3.0F - 2.0F * t);
            float sampled = this.targetGravity * smooth;
            return sampled < DEADZONE_CUTOFF ? 0.0F : sampled;
        }

        if (this.sealedMask == null) {
            return 0.0F;
        }
        int bx = Mth.floor(x) - this.minX;
        int by = Mth.floor(y) - this.minY;
        int bz = Mth.floor(z) - this.minZ;
        if (bx < 0 || bx >= this.sizeX || by < 0 || by >= this.sizeY || bz < 0 || bz >= this.sizeZ) {
            return 0.0F;
        }
        int idx = (by * this.sizeZ + bz) * this.sizeX + bx;
        return this.sealedMask.get(idx) ? this.targetGravity : 0.0F;
    }

    public boolean touchesBlockChange(int x, int y, int z) {
        return x >= this.minX - 1 && x <= this.maxX + 1
                && y >= this.minY - 1 && y <= this.maxY + 1
                && z >= this.minZ - 1 && z <= this.maxZ + 1;
    }

    public BlockPos origin() {
        return this.origin;
    }

    public GravityMode mode() {
        return this.mode;
    }

    public float targetGravity() {
        return this.targetGravity;
    }

    public float activeRadius() {
        return this.activeRadius;
    }

    public boolean previewVisible() {
        return this.previewVisible;
    }

    public int minX() {
        return this.minX;
    }

    public int minY() {
        return this.minY;
    }

    public int minZ() {
        return this.minZ;
    }

    public int maxX() {
        return this.maxX;
    }

    public int maxY() {
        return this.maxY;
    }

    public int maxZ() {
        return this.maxZ;
    }

    public int sealedCount() {
        return this.sealedCount;
    }
}
