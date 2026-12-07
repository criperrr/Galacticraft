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
import dev.galacticraft.mod.content.block.entity.machine.AutoLaunchMode;
import dev.galacticraft.mod.content.block.entity.machine.LaunchControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class LaunchControllerMenu extends MachineMenu<LaunchControllerBlockEntity> {
    public int localFrequency = 0;
    public int destinationFrequency = 0;
    public boolean autoLaunchEnabled = false;
    public int autoLaunchModeOrdinal = 0;
    public int customDelaySeconds = LaunchControllerBlockEntity.DEFAULT_CUSTOM_DELAY_SECONDS;
    public boolean chunkLoadEnabled = false;
    public boolean padLinked = false;
    public boolean rocketPresent = false;
    public boolean rocketLaunching = false;
    public boolean frequencyConflict = false;
    public boolean destinationValid = false;
    public boolean chunkTicketActive = false;
    public int dockedTicks = 0;
    public int effectiveDelayTicks = 0;
    public int rocketFuelPercent = 0;
    public int rocketCargoOccupied = 0;
    public int rocketCargoCapacity = 0;

    public LaunchControllerMenu(int syncId, ServerPlayer player, LaunchControllerBlockEntity machine) {
        super(GCMenuTypes.LAUNCH_CONTROLLER, syncId, player, machine);
    }

    public LaunchControllerMenu(int syncId, Inventory inv, BlockPos pos) {
        super(GCMenuTypes.LAUNCH_CONTROLLER, syncId, inv, pos, 86, 142);
    }

    public @NotNull AutoLaunchMode getAutoLaunchMode() {
        return AutoLaunchMode.byOrdinal(this.autoLaunchModeOrdinal);
    }

    @Override
    public boolean isFaceLocked(@NotNull dev.galacticraft.machinelib.api.util.BlockFace face) {
        return face != dev.galacticraft.machinelib.api.util.BlockFace.BACK
                && face != dev.galacticraft.machinelib.api.util.BlockFace.BOTTOM;
    }

    @Override
    public void registerData(@NotNull MenuData data) {
        super.registerData(data);
        data.registerInt(this.be::getLocalFrequency, v -> this.localFrequency = v);
        data.registerInt(this.be::getDestinationFrequency, v -> this.destinationFrequency = v);
        data.registerBoolean(this.be::isAutoLaunchEnabled, v -> this.autoLaunchEnabled = v);
        data.registerInt(this.be::getAutoLaunchModeOrdinal, v -> this.autoLaunchModeOrdinal = v);
        data.registerInt(this.be::getCustomDelaySeconds, v -> this.customDelaySeconds = v);
        data.registerBoolean(this.be::isChunkLoadEnabled, v -> this.chunkLoadEnabled = v);
        data.registerBoolean(this.be::isPadLinked, v -> this.padLinked = v);
        data.registerBoolean(this.be::isRocketPresent, v -> this.rocketPresent = v);
        data.registerBoolean(this.be::isRocketLaunching, v -> this.rocketLaunching = v);
        data.registerBoolean(this.be::isFrequencyConflict, v -> this.frequencyConflict = v);
        data.registerBoolean(this.be::isDestinationValid, v -> this.destinationValid = v);
        data.registerBoolean(this.be::isChunkTicketActive, v -> this.chunkTicketActive = v);
        data.registerInt(this.be::getDockedTicks, v -> this.dockedTicks = v);
        data.registerInt(this.be::getEffectiveDelayTicks, v -> this.effectiveDelayTicks = v);
        data.registerInt(this.be::getRocketFuelPercent, v -> this.rocketFuelPercent = v);
        data.registerInt(this.be::getRocketCargoOccupied, v -> this.rocketCargoOccupied = v);
        data.registerInt(this.be::getRocketCargoCapacity, v -> this.rocketCargoCapacity = v);
    }
}
