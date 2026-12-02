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

package dev.galacticraft.mod.content.vehicle.ai;

import dev.galacticraft.api.vehicle.ai.AutonomousVehicleContext;
import dev.galacticraft.api.vehicle.ai.ControlCommand;
import dev.galacticraft.api.vehicle.ai.NavStatus;
import dev.galacticraft.api.vehicle.ai.VehicleNavigator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * 6-DOF zero-gravity 3D vacuum navigator for {@link dev.galacticraft.api.vehicle.VehicleDomain#SPACE_MINER}.
 * <p>
 * Drives smooth 3D translation and nose alignment in the Asteroids dimension with 5-ray local
 * obstacle avoidance (zero chunk loads) and a smooth braking curve on approach.
 */
public final class SpaceMinerNavigator3D implements VehicleNavigator {
    private @Nullable BlockPos target;
    private NavStatus status = NavStatus.IDLE;
    private double arrivalTolerance = 3.0;
    private final BlockPos.MutableBlockPos probePos = new BlockPos.MutableBlockPos();

    public void setArrivalTolerance(double arrivalTolerance) {
        this.arrivalTolerance = Math.max(1.2, arrivalTolerance);
    }

    @Override
    public void setTarget(@NotNull BlockPos targetPos) {
        this.target = targetPos.immutable();
        this.status = NavStatus.FOLLOWING;
    }

    @Override
    public @Nullable BlockPos getTarget() {
        return this.target;
    }

    @Override
    public void tickPlanning(@NotNull ServerLevel level, @NotNull AutonomousVehicleContext vehicle, int maxNodesPerTick) {
        if (this.target == null) {
            this.status = NavStatus.IDLE;
            return;
        }
        Vec3 pos = vehicle.position();
        Vec3 goal = Vec3.atCenterOf(this.target);
        if (pos.distanceToSqr(goal) <= this.arrivalTolerance * this.arrivalTolerance) {
            this.status = NavStatus.ARRIVED;
        } else {
            this.status = NavStatus.FOLLOWING;
        }
    }

    @Override
    public @NotNull ControlCommand computeControl(@NotNull ServerLevel level, @NotNull AutonomousVehicleContext vehicle) {
        if (this.target == null) {
            this.status = NavStatus.IDLE;
            return ControlCommand.stop();
        }

        Vec3 pos = vehicle.position();
        Vec3 goal = Vec3.atCenterOf(this.target);
        Vec3 toGoal = goal.subtract(pos);
        double dist = toGoal.length();

        if (dist <= this.arrivalTolerance) {
            this.status = NavStatus.ARRIVED;
            // Face the target smoothly while holding station
            float yawRate = computeYawRate(vehicle.yawDeg(), toGoal.x, toGoal.z);
            return ControlCommand.rotorcraft(yawRate, 0.0F, 0.0F, 0.0F, false, false);
        }

        this.status = NavStatus.FOLLOWING;
        Vec3 dir = toGoal.scale(1.0 / dist);

        // 5-ray local obstacle avoidance (loaded chunks only — zero chunk loads)
        Vec3 avoid = computeAvoidance(level, pos, dir);
        Vec3 desiredDir = dir.add(avoid);
        double desiredLen = desiredDir.length();
        if (desiredLen > 1.0E-4) {
            desiredDir = desiredDir.scale(1.0 / desiredLen);
        } else {
            desiredDir = dir;
        }

        // Smooth braking curve as we approach target
        double speedScale = Mth.clamp((dist - this.arrivalTolerance * 0.5) / 14.0, 0.22, 1.0);
        float yawDeg = vehicle.yawDeg();
        float yawRate = computeYawRate(yawDeg, desiredDir.x, desiredDir.z);

        // Project desired world direction onto vehicle local forward/right axes
        double yawRad = Math.toRadians(yawDeg);
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = Math.cos(yawRad);
        double rightZ = Math.sin(yawRad);

        double localForward = (desiredDir.x * fwdX + desiredDir.z * fwdZ) * speedScale;
        double localRight = (desiredDir.x * rightX + desiredDir.z * rightZ) * speedScale;
        double localUp = desiredDir.y * speedScale;

        float cyclicPitch = (float) Mth.clamp(localForward * 22.0, -22.0, 22.0);
        float cyclicRoll = (float) Mth.clamp(localRight * 22.0, -22.0, 22.0);
        float collective = (float) Mth.clamp(localUp, -1.0, 1.0);

        return ControlCommand.rotorcraft(yawRate, collective, cyclicPitch, cyclicRoll, false, false);
    }

    private Vec3 computeAvoidance(ServerLevel level, Vec3 pos, Vec3 dir) {
        double lookAhead = 5.5;
        if (!isSolidLoaded(level, pos.x + dir.x * lookAhead, pos.y + dir.y * lookAhead, pos.z + dir.z * lookAhead)) {
            return Vec3.ZERO;
        }

        // Probe up, down, left, right to find an open detour corridor
        double rx = -dir.z;
        double rz = dir.x;
        double rLen = Math.hypot(rx, rz);
        if (rLen > 1.0E-4) {
            rx /= rLen;
            rz /= rLen;
        } else {
            rx = 1.0;
            rz = 0.0;
        }

        double ax = 0.0;
        double ay = 0.0;
        double az = 0.0;

        boolean upBlocked = isSolidLoaded(level, pos.x + dir.x * 4.0, pos.y + dir.y * 4.0 + 3.5, pos.z + dir.z * 4.0);
        boolean downBlocked = isSolidLoaded(level, pos.x + dir.x * 4.0, pos.y + dir.y * 4.0 - 3.5, pos.z + dir.z * 4.0);
        if (!upBlocked) {
            ay += 0.95;
        } else if (!downBlocked) {
            ay -= 0.95;
        } else {
            ay += 0.45;
        }

        boolean rightBlocked = isSolidLoaded(level, pos.x + dir.x * 4.0 + rx * 3.5, pos.y + dir.y * 4.0, pos.z + dir.z * 4.0 + rz * 3.5);
        boolean leftBlocked = isSolidLoaded(level, pos.x + dir.x * 4.0 - rx * 3.5, pos.y + dir.y * 4.0, pos.z + dir.z * 4.0 - rz * 3.5);
        if (!rightBlocked) {
            ax += rx * 0.85;
            az += rz * 0.85;
        } else if (!leftBlocked) {
            ax -= rx * 0.85;
            az -= rz * 0.85;
        }

        return new Vec3(ax, ay, az);
    }

    private boolean isSolidLoaded(ServerLevel level, double x, double y, double z) {
        this.probePos.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        if (!level.isLoaded(this.probePos)) {
            return false;
        }
        return !level.getBlockState(this.probePos).isAir();
    }

    private static float computeYawRate(float currentYawDeg, double dx, double dz) {
        if (dx * dx + dz * dz < 1.0E-4) {
            return 0.0F;
        }
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float delta = Mth.wrapDegrees(desiredYaw - currentYawDeg);
        return Mth.clamp(delta * 0.25F, -8.0F, 8.0F);
    }

    @Override
    public @NotNull NavStatus getStatus() {
        return this.status;
    }

    @Override
    public @NotNull List<Vec3> getCurrentPath() {
        if (this.target == null) {
            return Collections.emptyList();
        }
        return List.of(Vec3.atCenterOf(this.target));
    }

    @Override
    public void blacklistCell(@NotNull BlockPos pos, long gameTime, long ttlTicks) {
        // 3D open-vacuum navigator uses local ray avoidance; no 2D grid cell blacklist required.
    }

    @Override
    public void reset() {
        this.target = null;
        this.status = NavStatus.IDLE;
    }
}
