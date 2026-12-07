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

package dev.galacticraft.mod.screen;

import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.menu.MenuData;
import dev.galacticraft.mod.content.block.entity.machine.StationControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Container menu for {@link StationControllerBlockEntity}, syncing live numeric station telemetry
 * through MachineLib {@link MenuData} and station metadata via {@code StationControllerSyncPayload}.
 */
public class StationControllerMenu extends MachineMenu<StationControllerBlockEntity> {
    public final BlockPos blockPos;

    public boolean powered;
    public boolean isStationDimension;
    public boolean stationPublic;
    public int orbitSeconds;
    public int energyGenPerTick;
    public int energyUsePerTick;
    public int oxygenGenPerTick;
    public int oxygenUsePerTick;
    public int dockingPortCount;
    public int dockedRocketCount;
    public int sealedSealerCount;
    public int totalSealerCount;

    // Client-side metadata populated by StationControllerSyncPayload
    public String stationName = "";
    public String ownerName = "";
    public boolean canManage = false;
    public final List<String> trustedNames = new ArrayList<>();
    public boolean metadataSynced = false;

    public StationControllerMenu(int syncId, Player player, StationControllerBlockEntity machine) {
        super(GCMenuTypes.STATION_CONTROLLER, syncId, player, machine);
        this.blockPos = machine.getBlockPos();
        this.powered = machine.isPowered();
        this.isStationDimension = machine.isStationDimension();
        this.stationPublic = machine.isStationPublic();
        this.orbitSeconds = machine.getOrbitSeconds();
        this.energyGenPerTick = machine.getEnergyGenPerTick();
        this.energyUsePerTick = machine.getEnergyUsePerTick();
        this.oxygenGenPerTick = machine.getOxygenGenPerTick();
        this.oxygenUsePerTick = machine.getOxygenUsePerTick();
        this.dockingPortCount = machine.getDockingPortCount();
        this.dockedRocketCount = machine.getDockedRocketCount();
        this.sealedSealerCount = machine.getSealedSealerCount();
        this.totalSealerCount = machine.getTotalSealerCount();
    }

    public StationControllerMenu(int syncId, Inventory inv, BlockPos pos) {
        super(GCMenuTypes.STATION_CONTROLLER, syncId, inv, pos, 79, 134);
        this.blockPos = pos;
    }

    public void applyMetadata(String stationName, String ownerName, boolean stationPublic, boolean canManage, List<String> trusted) {
        this.stationName = stationName;
        this.ownerName = ownerName;
        this.stationPublic = stationPublic;
        this.canManage = canManage;
        this.trustedNames.clear();
        this.trustedNames.addAll(trusted);
        this.metadataSynced = true;
    }

    @Override
    public boolean isFaceLocked(@NotNull dev.galacticraft.machinelib.api.util.BlockFace face) {
        return face != dev.galacticraft.machinelib.api.util.BlockFace.BACK
                && face != dev.galacticraft.machinelib.api.util.BlockFace.BOTTOM;
    }

    @Override
    public void registerData(@NotNull MenuData data) {
        super.registerData(data);
        data.registerBoolean(this.be::isPowered, v -> this.powered = v);
        data.registerBoolean(this.be::isStationDimension, v -> this.isStationDimension = v);
        data.registerBoolean(this.be::isStationPublic, v -> this.stationPublic = v);
        data.registerInt(this.be::getOrbitSeconds, v -> this.orbitSeconds = v);
        data.registerInt(this.be::getEnergyGenPerTick, v -> this.energyGenPerTick = v);
        data.registerInt(this.be::getEnergyUsePerTick, v -> this.energyUsePerTick = v);
        data.registerInt(this.be::getOxygenGenPerTick, v -> this.oxygenGenPerTick = v);
        data.registerInt(this.be::getOxygenUsePerTick, v -> this.oxygenUsePerTick = v);
        data.registerInt(this.be::getDockingPortCount, v -> this.dockingPortCount = v);
        data.registerInt(this.be::getDockedRocketCount, v -> this.dockedRocketCount = v);
        data.registerInt(this.be::getSealedSealerCount, v -> this.sealedSealerCount = v);
        data.registerInt(this.be::getTotalSealerCount, v -> this.totalSealerCount = v);
    }
}
