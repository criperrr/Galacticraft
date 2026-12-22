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

package dev.galacticraft.mod.content.block.entity.machine;

import dev.galacticraft.api.difficulty.GCModDifficulty;
import dev.galacticraft.api.universe.celestialbody.CelestialBody;
import dev.galacticraft.machinelib.api.block.entity.MachineBlockEntity;
import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.machinelib.api.machine.MachineStatuses;
import dev.galacticraft.machinelib.api.storage.StorageSpec;
import dev.galacticraft.machinelib.api.util.EnergySource;
import dev.galacticraft.mod.api.block.entity.SolarPanel;
import dev.galacticraft.mod.difficulty.DifficultyProfileSavedData;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.wear.MachineMaintenanceHost;
import dev.galacticraft.mod.world.dimension.GCDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public abstract class AbstractSolarPanelBlockEntity extends MachineBlockEntity implements SolarPanel {
    public static final float SPEED = Mth.DEG_TO_RAD * 0.5F;
    public static final float DAWN = 4.0F * Mth.PI / 3.0F;
    public static final float SUNRISE = 1.5F * Mth.PI;
    public static final float NOON = 0.0F;
    public static final float SUNSET = 0.5F * Mth.PI;
    public static final float DUSK = 2.0F * Mth.PI / 3.0F;
    public static final float MIDNIGHT = Mth.PI;
    public static final float MIN = 5.0F * Mth.PI / 3.0F;
    public static final float MAX = Mth.PI / 3.0F;

    public static final int CHARGE_SLOT = 0;
    protected final boolean[] blockage = new boolean[9];
    protected int blocked = 0;
    private boolean blockageInitialized = false;
    private final BlockPos.MutableBlockPos skyCheckPos = new BlockPos.MutableBlockPos();
    private final EnergySource energySource = new EnergySource(this);
    public long currentEnergyGeneration = 0;
    private long dayLength = 24000;
    private float tilt = NOON;

    public AbstractSolarPanelBlockEntity(BlockEntityType<? extends AbstractSolarPanelBlockEntity> type, BlockPos pos, BlockState state, StorageSpec spec) {
        super(type, pos, state, spec);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.blockageInitialized = false;
        Holder<CelestialBody<?, ?>> holder = level.galacticraft$getCelestialBody();
        if (holder != null) {
            this.dayLength = holder.value().dayLength();
        }
    }

    @Override
    public void tickConstant(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        profiler.push("charge");
        this.drainPowerToSlot(CHARGE_SLOT);
        profiler.popPush("blockage");
        if (!this.blockageInitialized || (level.getGameTime() + pos.asLong()) % 20L == 0L) {
            this.blockageInitialized = true;
            this.blocked = 0;
            int px = pos.getX();
            int py = pos.getY() + 2;
            int pz = pos.getZ();
            BlockPos.MutableBlockPos cursor = this.skyCheckPos;
            for (int x = -1; x < 2; x++) {
                for (int z = -1; z < 2; z++) {
                    cursor.set(px + x, py, pz + z);
                    //noinspection AssignmentUsedAsCondition
                    if (this.blockage[(z + 1) * 3 + (x + 1)] = !level.canSeeSky(cursor)) {
                        this.blocked++;
                    }
                }
            }
        }
        profiler.pop();
    }

    @Override
    public @NotNull MachineStatus tick(@NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ProfilerFiller profiler) {
        profiler.push("push_energy");
        this.energySource.trySpreadEnergy(level, pos, state);
        profiler.pop();
        if (this.blocked >= 9) {
            this.currentEnergyGeneration = 0;
            return GCMachineStatuses.BLOCKED;
        }
        if (this.energyStorage().isFull()) {
            this.currentEnergyGeneration = 0;
            return MachineStatuses.CAPACITOR_FULL;
        }
        MachineStatus status = null;
        double multiplier;
        GCModDifficulty difficulty = DifficultyProfileSavedData.get(level).getDifficulty();
        if (this instanceof MachineMaintenanceHost host && host.gc$getMaintenanceSpec() != null && difficulty != GCModDifficulty.EASY) {
            host.gc$ensureComponentsInitialized(difficulty);
            if (host.gc$isHardcoreComponentLayout()) {
                double effectiveCells = 0.0;
                double installedHealthyCells = 0.0;
                for (int i = 0; i < 9; i++) {
                    float cellEff = host.gc$getSlotEfficiency(i, difficulty);
                    installedHealthyCells += cellEff;
                    if (!this.blockage[i]) {
                        effectiveCells += cellEff;
                    }
                }
                if (installedHealthyCells <= 0.001) {
                    this.currentEnergyGeneration = 0;
                    return GCMachineStatuses.MISSING_COMPONENTS;
                }
                multiplier = effectiveCells / 9.0;
                if (effectiveCells < 8.999) {
                    status = GCMachineStatuses.PARTIALLY_GENERATING;
                }
            } else {
                float maintEff = host.gc$getMaintenanceEfficiency(difficulty);
                if (maintEff <= 0.001F) {
                    this.currentEnergyGeneration = 0;
                    return GCMachineStatuses.MISSING_COMPONENTS;
                }
                multiplier = (this.blocked == 0 ? 1.0 : (9.0 - this.blocked) / 9.0) * maintEff;
                if (this.blocked > 0 || maintEff < 0.999F) {
                    status = GCMachineStatuses.PARTIALLY_GENERATING;
                }
            }
        } else {
            multiplier = this.blocked == 0 ? 1.0 : (9.0 - this.blocked) / 9.0;
            if (this.blocked > 0) status = GCMachineStatuses.PARTIALLY_GENERATING;
        }
        if (level.isThundering()) {
            if (status == null) status = GCMachineStatuses.PARTIALLY_GENERATING;
            multiplier *= 0.1;
        } else if (level.isRaining()) {
            if (status == null) status = GCMachineStatuses.PARTIALLY_GENERATING;
            multiplier *= 0.5;
        }

        if (level.dimension().equals(GCDimensions.VENUS)) {
            if (pos.getY() < 200) {
                if (status == null) status = GCMachineStatuses.PARTIALLY_GENERATING;
                multiplier *= 0.1;
            } else {
                multiplier *= 1.5;
            }
        }
        double disasterSolarMult = dev.galacticraft.mod.disaster.PlanetaryDisasterManager.getSolarOutputMultiplier(level);
        if (disasterSolarMult < 0.999D) {
            if (status == null) status = GCMachineStatuses.PARTIALLY_GENERATING;
            multiplier *= disasterSolarMult;
        } else if (disasterSolarMult > 1.001D) {
            multiplier *= disasterSolarMult;
        }
        long time = this.dayLength > 0 ? Math.floorMod(level.getDayTime(), this.dayLength) : 0L;
        // Align day/night status directly with sun elevation cos(sunAngle) so HUD, sky, and gJ/t always match 1:1
        double sunCos = Math.cos(level.getSunAngle(1.0F));
        if (sunCos <= 0.0) {
            status = GCMachineStatuses.NOT_GENERATING;
        }
        if (time > this.dayLength / 4) time = this.dayLength / 2 - time;

        profiler.push("transaction");
        this.currentEnergyGeneration = sunCos <= 0.0 ? 0L : this.calculateEnergyProduction(time, multiplier);
        this.energyStorage().insert(this.currentEnergyGeneration);
        profiler.pop();
        return status == null ? GCMachineStatuses.GENERATING : status;
    }

    protected abstract long calculateEnergyProduction(long time, double multiplier);

    @Override
    public float getTilt(float tickDelta) {
        float angle = NOON;
        if (!this.followsSun()) return angle;

        if (this.isActive()) {
            // Angle in radians - 0 noon, pi/2 sunset, pi midnight, 3pi/2 sunrise
            angle = this.level.getSunAngle(tickDelta);

            if (angle > DUSK && angle < DAWN) {
                if (this.nightCollection()) {
                    angle -= Mth.PI;
                } else {
                    angle = NOON;
                }
            } else if ((angle > SUNSET && angle <= DUSK) || (angle >= DAWN && angle < SUNRISE)) {
                if (this.nightCollection()) {
                    angle = -MAX;
                } else {
                    angle = NOON;
                }
            } else if (angle >= SUNRISE && angle < MIN) {
                angle = -MAX;
            } else if (angle <= SUNSET && angle > MAX) {
                angle = MAX;
            } else if (angle >= SUNRISE) {
                angle -= 2 * Mth.PI;
            }
        }

        this.tilt += Mth.clamp(angle - this.tilt, -SPEED, SPEED);
        return this.tilt;
    }

    @Override
    public boolean @NotNull [] getBlockage() {
        return this.blockage;
    }

    @Override
    public SolarPanelSource getSource() {
        if (this.level.dimensionType().hasCeiling()) return SolarPanelSource.NO_LIGHT_SOURCE;
        // Match calculateEnergyProduction: night whenever Sun is below horizon (cos(sunAngle) <= 0)
        if (Math.cos(this.level.getSunAngle(1.0F)) <= 0.0) return SolarPanelSource.NIGHT;
        if (this.level.isThundering()) return SolarPanelSource.STORMY;
        if (this.level.isRaining()) return SolarPanelSource.OVERCAST;
        return SolarPanelSource.DAY;
    }

    @Override
    public long getCurrentEnergyGeneration() {
        return this.currentEnergyGeneration;
    }
}