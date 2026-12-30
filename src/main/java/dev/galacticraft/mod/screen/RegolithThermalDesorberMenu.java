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
import dev.galacticraft.mod.content.block.entity.machine.RegolithThermalDesorberBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronized menu for the {@code 4x2x2} Regolith Thermal Desorber (32-bit {@link MenuData}).
 */
public class RegolithThermalDesorberMenu extends MachineMenu<RegolithThermalDesorberBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int temperature = RegolithThermalDesorberBlockEntity.AMBIENT_TEMP_C;
    private int vacuumPercent = 0;
    private int progress = 0;
    private int maxProgress = 100;
    private int heaterEnabled = 1;
    private int packedPortModes = 0;

    public RegolithThermalDesorberMenu(int syncId, @NotNull Inventory inv, @NotNull RegolithThermalDesorberBlockEntity be) {
        super(GCMenuTypes.REGOLITH_THERMAL_DESORBER, syncId, inv.player, be);
        be.onMenuOpened(inv.player);
    }

    public RegolithThermalDesorberMenu(int syncId, @NotNull Inventory inv, @NotNull BlockPos pos) {
        super(GCMenuTypes.REGOLITH_THERMAL_DESORBER, syncId, inv, pos, 37, 124);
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
        data.registerInt(this.be::getTemperature, v -> this.temperature = v);
        data.registerInt(this.be::getVacuumPercent, v -> this.vacuumPercent = v);
        data.registerInt(this.be::getProgress, v -> this.progress = v);
        data.registerInt(this.be::getMaxProgress, v -> this.maxProgress = Math.max(1, v));
        data.registerInt(() -> this.be.isHeaterEnabled() ? 1 : 0, v -> this.heaterEnabled = v);
        data.registerInt(this.be::getPackedPortModes, v -> this.packedPortModes = v);
    }

    public int getTemperature() { return this.temperature; }
    public int getVacuumPercent() { return this.vacuumPercent; }
    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return Math.max(1, this.maxProgress); }
    public boolean isHeaterEnabled() { return this.heaterEnabled != 0; }

    public @NotNull MultiblockPortMode getPortMode(int portNumber, @NotNull IoPortRole fallback) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }
}
