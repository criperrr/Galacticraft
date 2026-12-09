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

package dev.galacticraft.mod.content.entity.orbital;

import dev.galacticraft.api.entity.orbital.ZeroGPropulsionProvider;
import dev.galacticraft.api.gravity.GravityFieldLookup;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Contextual 0g swimming helpers and orbital safety envelope logic for space stations.
 */
public final class OrbitalZeroGMovementHelper {
    public static final double STATION_CORE_X = 10.5D;
    public static final double STATION_CORE_Y = 62.0D;
    public static final double STATION_CORE_Z = 3.5D;

    public static final double STATION_PROXIMITY_RADIUS = 2.5D;
    private static final double STATION_PROXIMITY_RADIUS_SQR = STATION_PROXIMITY_RADIUS * STATION_PROXIMITY_RADIUS;

    public static final double ORBITAL_WARN_RADIUS = 128.0D;
    public static final double ORBITAL_CLAMP_RADIUS = 160.0D;
    public static final double ORBITAL_MIN_Y = -32.0D;
    private static final double ORBITAL_WARN_RADIUS_SQR = ORBITAL_WARN_RADIUS * ORBITAL_WARN_RADIUS;
    private static final double ORBITAL_CLAMP_RADIUS_SQR = ORBITAL_CLAMP_RADIUS * ORBITAL_CLAMP_RADIUS;

    private static final ThreadLocal<BlockPos.MutableBlockPos> MUTABLE_POS = ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

    private OrbitalZeroGMovementHelper() {
    }

    /**
     * Returns true when the player is inside a pressurized room or within 2.5 blocks of
     * structural solid blocks so they can push off walls and swim freely in 0g.
     */
    public static boolean isInsideStationContext(Level level, Player player) {
        if (level == null || player == null) {
            return false;
        }

        double cx = player.getX();
        double cy = player.getY() + player.getBbHeight() * 0.5D;
        double cz = player.getZ();

        int bx = Mth.floor(cx);
        int by = Mth.floor(cy);
        int bz = Mth.floor(cz);

        BlockPos.MutableBlockPos cursor = MUTABLE_POS.get();
        cursor.set(bx, by, bz);

        // Sealed rooms on vacuum worlds always count as interior station context.
        if (!level.getDefaultBreathable() && level.isBreathable(cursor)) {
            return true;
        }

        for (int dy = -2; dy <= 2; dy++) {
            int y = by + dy;
            double ddy = (y + 0.5D) - cy;
            double ddySq = ddy * ddy;
            if (ddySq > STATION_PROXIMITY_RADIUS_SQR) {
                continue;
            }
            for (int dx = -2; dx <= 2; dx++) {
                int x = bx + dx;
                double ddx = (x + 0.5D) - cx;
                double dxySq = ddySq + ddx * ddx;
                if (dxySq > STATION_PROXIMITY_RADIUS_SQR) {
                    continue;
                }
                for (int dz = -2; dz <= 2; dz++) {
                    int z = bz + dz;
                    double ddz = (z + 0.5D) - cz;
                    if (dxySq + ddz * ddz > STATION_PROXIMITY_RADIUS_SQR) {
                        continue;
                    }
                    cursor.set(x, y, z);
                    BlockState state = level.getBlockState(cursor);
                    if (!state.isAir() && !state.getCollisionShape(level, cursor).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Returns true when the player can actively accelerate in 0g (inside station context or equipped
     * with an active EVA propulsion / tether provider).
     */
    public static boolean canPropelInZeroG(Level level, Player player) {
        return isInsideStationContext(level, player)
                || ZeroGPropulsionProvider.canAnyPropelInOpenVacuum(player)
                || ZeroGPropulsionProvider.hasAnyActiveTether(player);
    }

    /**
     * Returns true when the player should assume the horizontal 0g swimming pose.
     */
    public static boolean shouldUseZeroGSwimPose(Player player) {
        if (player == null
                || player.onGround()
                || player.getAbilities().flying
                || player.isPassenger()
                || player.isSpectator()
                || player.isSleeping()
                || player.isInWater()) {
            return false;
        }
        Level level = player.level();
        if (!GravityFieldLookup.isZeroGravity(level, player.getX(), player.getY() + 0.5D, player.getZ())) {
            return false;
        }
        // EVA spacewalks stay upright ("em pé") like a NASA EMU/SAFER astronaut instead of horizontal swimming
        if (dev.galacticraft.mod.content.item.EvaRcsTankItem.isWearingEvaChestplate(player)) {
            return false;
        }
        return !ZeroGPropulsionProvider.isAnyMagneticallyAnchored(player);
    }

    /**
     * Maintains a safe orbital perimeter around space stations so players never fall into the void
     * or drop back to the parent planet.
     */
    public static void tickOrbitalSafetyEnvelope(ServerLevel level) {
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        if (holder == null || !holder.value().isSatellite()) {
            return;
        }

        List<ServerPlayer> players = level.players();
        long gameTime = level.getGameTime();
        for (int i = 0, size = players.size(); i < size; i++) {
            ServerPlayer player = players.get(i);
            if (player.isSpectator() || player.isPassenger()) {
                continue;
            }

            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();

            double dx = px - STATION_CORE_X;
            double dy = py - STATION_CORE_Y;
            double dz = pz - STATION_CORE_Z;
            double horizDistSqr = dx * dx + dz * dz;

            boolean belowFloor = py < ORBITAL_MIN_Y;
            boolean beyondClamp = horizDistSqr > ORBITAL_CLAMP_RADIUS_SQR || Math.abs(dy) > ORBITAL_CLAMP_RADIUS;

            if (belowFloor || beyondClamp) {
                if (belowFloor) {
                    player.setPos(px, ORBITAL_MIN_Y, pz);
                    py = ORBITAL_MIN_Y;
                    dy = py - STATION_CORE_Y;
                }
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (dist > 0.001D) {
                    double pull = 0.08D;
                    Vec3 current = player.getDeltaMovement();
                    double vx = Mth.clamp(current.x - (dx / dist) * pull, -0.6D, 0.6D);
                    double vy = Mth.clamp(current.y - (dy / dist) * pull + (belowFloor ? 0.08D : 0.0D), -0.6D, 0.6D);
                    double vz = Mth.clamp(current.z - (dz / dist) * pull, -0.6D, 0.6D);
                    player.setDeltaMovement(vx, vy, vz);
                    player.hurtMarked = true;
                }
                player.resetFallDistance();
                if ((gameTime + i) % 40L == 0L) {
                    player.displayClientMessage(
                            Component.translatable("ui.galacticraft.orbital_boundary_return").withStyle(ChatFormatting.GOLD),
                            true
                    );
                }
            } else if (horizDistSqr > ORBITAL_WARN_RADIUS_SQR && (gameTime + i) % 40L == 0L) {
                player.displayClientMessage(
                        Component.translatable("ui.galacticraft.orbital_boundary_warning").withStyle(ChatFormatting.YELLOW),
                        true
                );
            }
        }
    }
}
