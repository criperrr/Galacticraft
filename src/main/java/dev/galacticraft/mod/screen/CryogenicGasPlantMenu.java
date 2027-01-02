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
import dev.galacticraft.mod.content.block.entity.machine.CryogenicGasPlantBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronized menu for the {@code 3x2x2} Cryogenic Gas Plant multiblock ({@code 236x212}).
 */
public class CryogenicGasPlantMenu extends MachineMenu<CryogenicGasPlantBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int operatingMode = CryogenicGasPlantBlockEntity.MODE_EXTRACT_ATMOSPHERE;
    private int progress = 0;
    private int planetCode = CryogenicGasPlantBlockEntity.PLANET_VACUUM;
    private int pressureMilliAtm = 0;
    private int packedPortModes = 0;

    public CryogenicGasPlantMenu(int syncId, @NotNull ServerPlayer player, @NotNull CryogenicGasPlantBlockEntity machine) {
        super(GCMenuTypes.CRYOGENIC_GAS_PLANT, syncId, player, machine);
        machine.onMenuOpened(player);
    }

    public CryogenicGasPlantMenu(int syncId, @NotNull Inventory inv, @NotNull BlockPos pos) {
        super(GCMenuTypes.CRYOGENIC_GAS_PLANT, syncId, inv, pos, 37, 126);
        if (this.be != null) {
            this.operatingMode = this.be.getOperatingMode();
            this.progress = this.be.getProgress();
            this.planetCode = this.be.getPlanetCode();
            this.pressureMilliAtm = this.be.getPressureMilliAtm();
            this.packedPortModes = this.be.getPackedPortModes();
        }
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        if (this.be != null) {
            this.be.onMenuClosed(player);
        }
    }

    @Override
    public boolean isBoundTo(@NotNull BlockPos pos) {
        return this.be != null && this.be.getBlockPos().equals(pos);
    }

    @Override
    public void registerData(@NotNull MenuData data) {
        super.registerData(data);
        data.registerInt(this.be::getOperatingMode, v -> this.operatingMode = v);
        data.registerInt(this.be::getProgress, v -> this.progress = v);
        data.registerInt(this.be::getPlanetCode, v -> this.planetCode = v);
        data.registerInt(this.be::getPressureMilliAtm, v -> this.pressureMilliAtm = v);
        data.registerInt(this.be::getPackedPortModes, v -> this.packedPortModes = v);
    }

    public int getOperatingMode() { return this.operatingMode; }
    public int getProgress() { return this.progress; }
    public int getPlanetCode() { return this.planetCode; }
    public int getPressureMilliAtm() { return this.pressureMilliAtm; }

    public void setClientOperatingMode(int mode) {
        this.operatingMode = mode;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber, @NotNull IoPortRole fallback) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }
}
