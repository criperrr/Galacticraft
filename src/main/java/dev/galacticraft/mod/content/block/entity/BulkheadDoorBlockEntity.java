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

package dev.galacticraft.mod.content.block.entity;

import dev.galacticraft.api.atmosphere.AtmosphereEvents;
import dev.galacticraft.api.atmosphere.AtmosphereState;
import dev.galacticraft.api.atmosphere.RoomSnapshot;
import dev.galacticraft.mod.atmosphere.RoomRecord;
import dev.galacticraft.mod.atmosphere.RoomRegistry;
import dev.galacticraft.mod.content.GCBlockEntityTypes;
import dev.galacticraft.mod.content.block.special.BulkheadDoorBlock;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Automated containment controller for {@link BulkheadDoorBlock} (PLAN_15 §4.1).
 * <p>
 * When an adjacent room enters {@link AtmosphereState#LEAKING} below {@code 0.95} atm,
 * schedules closure in 40 ticks, fires {@link AtmosphereEvents#BULKHEAD_CLOSING}, safely
 * pushes entities {@code 0.35} blocks toward the higher {@code P*f} side when unobstructed
 * (deferring up to 20 ticks for obstructed spaces or vehicles), and supports 60-tick emergency
 * Shift+Use override.
 */
public class BulkheadDoorBlockEntity extends BlockEntity {
    public static final int AUTO_CLOSE_DELAY_TICKS = 40;
    public static final int MAX_DEFER_TICKS = 20;
    public static final int EMERGENCY_OVERRIDE_TICKS = 60;
    public static final double SAFE_PUSH_DISTANCE = 0.35;
    public static final double LEAK_TRIGGER_PRESSURE = 0.95;

    private int closeCountdown = -1;
    private int deferTicks = 0;
    private int overrideTicks = 0;
    private int triggeringRoomId = -1;

    public BulkheadDoorBlockEntity(BlockPos pos, BlockState state) {
        super(GCBlockEntityTypes.BULKHEAD_DOOR, pos, state);
    }

    public int getCloseCountdown() {
        return this.closeCountdown;
    }

    public int getOverrideTicks() {
        return this.overrideTicks;
    }

    public void activateEmergencyOverride() {
        this.overrideTicks = EMERGENCY_OVERRIDE_TICKS;
        this.closeCountdown = -1;
        this.deferTicks = 0;
        this.setChanged();
    }

    public void clearScheduledClose() {
        this.closeCountdown = -1;
        this.deferTicks = 0;
        this.triggeringRoomId = -1;
        this.setChanged();
    }

    @Override
    public void setLevel(@NotNull Level level) {
        super.setLevel(level);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            RoomRegistry registry = serverLevel.galacticraft$getSealerManager().getRoomRegistry();
            if (registry != null) {
                registry.registerListener(this.worldPosition, this::onRoomUpdated);
                registry.registerListener(this.worldPosition.above(), this::onRoomUpdated);
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && !this.level.isClientSide && this.level instanceof ServerLevel serverLevel) {
            RoomRegistry registry = serverLevel.galacticraft$getSealerManager().getRoomRegistry();
            if (registry != null) {
                registry.unregisterListener(this.worldPosition);
                registry.unregisterListener(this.worldPosition.above());
            }
        }
    }

    private void onRoomUpdated(@Nullable RoomRecord room) {
        if (room == null || this.level == null || this.level.isClientSide) {
            return;
        }
        BlockState state = this.getBlockState();
        if (!state.hasProperty(BulkheadDoorBlock.AUTO_MODE) || !state.getValue(BulkheadDoorBlock.AUTO_MODE)) {
            return;
        }
        if (!state.getValue(BulkheadDoorBlock.OPEN) || this.overrideTicks > 0) {
            return;
        }
        if (shouldTriggerAutoClose(room) && this.closeCountdown < 0) {
            this.closeCountdown = AUTO_CLOSE_DELAY_TICKS;
            this.deferTicks = 0;
            this.triggeringRoomId = room.id;
            this.setChanged();
        }
    }

    private static boolean shouldTriggerAutoClose(@NotNull RoomRecord room) {
        if (room.state == AtmosphereState.DEPRESSURIZED && !room.breaches.isEmpty()) {
            return true;
        }
        return (room.state == AtmosphereState.LEAKING || room.state == AtmosphereState.CONTAMINATED)
                && room.pressure() < LEAK_TRIGGER_PRESSURE;
    }

    public static void serverTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull BulkheadDoorBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!state.getValue(BulkheadDoorBlock.AUTO_MODE)) {
            if (be.closeCountdown >= 0) {
                be.clearScheduledClose();
            }
            return;
        }

        // 1. Emergency override countdown
        if (be.overrideTicks > 0) {
            be.overrideTicks--;
            if (be.overrideTicks == 0 && state.getValue(BulkheadDoorBlock.OPEN)) {
                RoomRecord leaking = findLeakingAdjacentRoom(serverLevel, pos, state.getValue(BulkheadDoorBlock.FACING));
                if (leaking != null) {
                    be.triggeringRoomId = leaking.id;
                    be.attemptSafeClose(serverLevel, pos, state, leaking);
                }
            }
            return;
        }

        // 2. Poll adjacent rooms at 4 Hz in case doorway sits between two rooms and wasn't in shell index yet
        if (state.getValue(BulkheadDoorBlock.OPEN) && be.closeCountdown < 0 && (level.getGameTime() + pos.asLong()) % 5L == 0L) {
            RoomRecord leaking = findLeakingAdjacentRoom(serverLevel, pos, state.getValue(BulkheadDoorBlock.FACING));
            if (leaking != null) {
                be.closeCountdown = AUTO_CLOSE_DELAY_TICKS;
                be.deferTicks = 0;
                be.triggeringRoomId = leaking.id;
                be.setChanged();
            }
        }

        // 3. Active auto-close countdown
        if (be.closeCountdown >= 0) {
            if (!state.getValue(BulkheadDoorBlock.OPEN)) {
                be.clearScheduledClose();
                return;
            }
            if (be.closeCountdown > 0) {
                be.closeCountdown--;
                return;
            }
            RoomRegistry registry = serverLevel.galacticraft$getSealerManager().getRoomRegistry();
            RoomRecord triggering = registry != null && be.triggeringRoomId > 0
                    ? registry.getRoomById(be.triggeringRoomId)
                    : findLeakingAdjacentRoom(serverLevel, pos, state.getValue(BulkheadDoorBlock.FACING));
            if (triggering == null || !shouldTriggerAutoClose(triggering)) {
                be.clearScheduledClose();
                return;
            }
            be.attemptSafeClose(serverLevel, pos, state, triggering);
        }
    }

    private void attemptSafeClose(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull RoomRecord triggering) {
        RoomSnapshot snapshot = RoomRegistry.toSnapshot(triggering);
        TriState decision = AtmosphereEvents.BULKHEAD_CLOSING.invoker().onBulkheadClosing(level, pos, snapshot);
        if (decision == TriState.FALSE) {
            this.clearScheduledClose();
            return;
        }

        Direction facing = state.getValue(BulkheadDoorBlock.FACING);
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        BlockPos frontPos = pos.relative(facing);
        BlockPos backPos = pos.relative(facing.getOpposite());
        double pfFront = sampleBreathablePressure(registry, frontPos);
        double pfBack = sampleBreathablePressure(registry, backPos);
        Direction higherDir;
        if (Math.abs(pfFront - pfBack) < 1e-6 && registry != null) {
            boolean frontInRoom = registry.getInteriorRoomAt(frontPos.getX(), frontPos.getY(), frontPos.getZ()) != null;
            boolean backInRoom = registry.getInteriorRoomAt(backPos.getX(), backPos.getY(), backPos.getZ()) != null;
            higherDir = (backInRoom && !frontInRoom) ? facing.getOpposite() : facing;
        } else {
            higherDir = pfFront >= pfBack ? facing : facing.getOpposite();
        }
        Direction lowerDir = higherDir.getOpposite();

        AABB doorway = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.0, pos.getZ() + 1.0);
        List<Entity> occupants = level.getEntities((Entity) null, doorway, e -> e.isAlive() && !e.isSpectator());

        if (!occupants.isEmpty()) {
            Vec3 preferredDelta = new Vec3(higherDir.getStepX() * SAFE_PUSH_DISTANCE, 0.0, higherDir.getStepZ() * SAFE_PUSH_DISTANCE);
            boolean needsDefer = false;
            for (Entity entity : occupants) {
                boolean isVehicleOrMounted = entity.isVehicle() || entity.isPassenger()
                        || entity instanceof AbstractMinecart || entity instanceof Boat;
                boolean preferredClear = level.noCollision(entity, entity.getBoundingBox().move(preferredDelta));
                if (isVehicleOrMounted || !preferredClear) {
                    needsDefer = true;
                    break;
                }
            }
            if (needsDefer && this.deferTicks < MAX_DEFER_TICKS) {
                this.deferTicks++;
                this.closeCountdown = 0;
                return;
            }

            // Perform safe eviction push (prefer higher P*f side; fallback to opposite only if higher is physically blocked after deferral)
            Vec3 fallbackDelta = new Vec3(lowerDir.getStepX() * SAFE_PUSH_DISTANCE, 0.0, lowerDir.getStepZ() * SAFE_PUSH_DISTANCE);
            for (Entity entity : occupants) {
                if (level.noCollision(entity, entity.getBoundingBox().move(preferredDelta))) {
                    entity.setPos(entity.getX() + preferredDelta.x, entity.getY(), entity.getZ() + preferredDelta.z);
                    entity.hurtMarked = true;
                } else if (this.deferTicks >= MAX_DEFER_TICKS && level.noCollision(entity, entity.getBoundingBox().move(fallbackDelta))) {
                    entity.setPos(entity.getX() + fallbackDelta.x, entity.getY(), entity.getZ() + fallbackDelta.z);
                    entity.hurtMarked = true;
                }
            }
        }

        BulkheadDoorBlock.setOpen(level, pos, false);
        this.clearScheduledClose();
    }

    private static double sampleBreathablePressure(@Nullable RoomRegistry registry, @NotNull BlockPos pos) {
        if (registry == null) {
            return 0.0;
        }
        RoomRecord room = registry.getInteriorRoomAt(pos.getX(), pos.getY(), pos.getZ());
        return room != null ? room.breathablePressure() : 0.0;
    }

    private static @Nullable RoomRecord findLeakingAdjacentRoom(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull Direction facing) {
        RoomRegistry registry = level.galacticraft$getSealerManager().getRoomRegistry();
        if (registry == null) {
            return null;
        }
        RoomRecord front = registry.getInteriorRoomAt(pos.getX() + facing.getStepX(), pos.getY(), pos.getZ() + facing.getStepZ());
        if (front != null && shouldTriggerAutoClose(front)) {
            return front;
        }
        Direction opp = facing.getOpposite();
        RoomRecord back = registry.getInteriorRoomAt(pos.getX() + opp.getStepX(), pos.getY(), pos.getZ() + opp.getStepZ());
        if (back != null && shouldTriggerAutoClose(back)) {
            return back;
        }
        return null;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("closeCountdown", this.closeCountdown);
        tag.putInt("deferTicks", this.deferTicks);
        tag.putInt("overrideTicks", this.overrideTicks);
        tag.putInt("triggeringRoomId", this.triggeringRoomId);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.closeCountdown = tag.contains("closeCountdown") ? tag.getInt("closeCountdown") : -1;
        this.deferTicks = tag.getInt("deferTicks");
        this.overrideTicks = tag.getInt("overrideTicks");
        this.triggeringRoomId = tag.contains("triggeringRoomId") ? tag.getInt("triggeringRoomId") : -1;
    }
}
