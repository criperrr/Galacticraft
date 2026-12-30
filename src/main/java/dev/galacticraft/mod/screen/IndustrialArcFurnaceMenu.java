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

import dev.galacticraft.api.component.AlloyFormulation;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.menu.MenuData;
import dev.galacticraft.mod.content.block.entity.machine.IndustrialArcFurnaceBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronized MachineLib menu for the {@code 3x2x2} Industrial Arc Furnace ({@code 232x204} V4 Dark Titanium GUI).
 * Uses full 32-bit {@link MenuData#registerInt} channels for telemetry and per-port I/O mode sync.
 */
public class IndustrialArcFurnaceMenu extends MachineMenu<IndustrialArcFurnaceBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int progress;
    private int maxProgress = 160;
    private int temperatureK = IndustrialArcFurnaceBlockEntity.AMBIENT_TEMP_K;
    private int ratioIndex = AlloyFormulation.Ratio.R70_30.index();
    private int treatmentIndex = AlloyFormulation.Treatment.ANNEALED.index();
    private int leverEngaged = 1;
    private int packedPortModes = IndustrialArcFurnaceBlockEntity.DEFAULT_PACKED_PORT_MODES;

    public IndustrialArcFurnaceMenu(int syncId, @NotNull ServerPlayer player, @NotNull IndustrialArcFurnaceBlockEntity machine) {
        super(GCMenuTypes.INDUSTRIAL_ARC_FURNACE, syncId, player, machine);
        machine.onMenuOpened(player);
    }

    public IndustrialArcFurnaceMenu(int syncId, @NotNull Inventory inventory, @NotNull BlockPos pos) {
        super(GCMenuTypes.INDUSTRIAL_ARC_FURNACE, syncId, inventory, pos, 37, 124);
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
        data.registerInt(this.be::getProgress, v -> this.progress = v);
        data.registerInt(this.be::getMaxProgress, v -> this.maxProgress = Math.max(1, v));
        data.registerInt(this.be::getTemperatureK, v -> this.temperatureK = v);
        data.registerInt(() -> this.be.getRatio().index(), v -> this.ratioIndex = v);
        data.registerInt(() -> this.be.getTreatment().index(), v -> this.treatmentIndex = v);
        data.registerInt(() -> this.be.isLeverEngaged() ? 1 : 0, v -> this.leverEngaged = v);
        data.registerInt(this.be::getPackedPortModes, v -> this.packedPortModes = v);
    }

    public int getProgress() {
        return this.progress;
    }

    public int getMaxProgress() {
        return Math.max(1, this.maxProgress);
    }

    public int getTemperatureK() {
        return this.temperatureK;
    }

    public @NotNull AlloyFormulation.Ratio getRatio() {
        return AlloyFormulation.Ratio.byIndex(this.ratioIndex);
    }

    public @NotNull AlloyFormulation.Treatment getTreatment() {
        return AlloyFormulation.Treatment.byIndex(this.treatmentIndex);
    }

    public boolean isLeverEngaged() {
        return this.leverEngaged != 0;
    }

    public int getPackedPortModes() {
        return this.packedPortModes;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber, @NotNull IoPortRole fallback) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }
}
