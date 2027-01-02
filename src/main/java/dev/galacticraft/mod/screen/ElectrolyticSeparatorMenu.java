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
import dev.galacticraft.mod.content.block.entity.machine.ElectrolyticSeparatorBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class ElectrolyticSeparatorMenu extends MachineMenu<ElectrolyticSeparatorBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int progress = 0;
    private int maxProgress = 20;
    private int electrodeAmps = 0;
    private int cellVoltageMv = 0;
    private int currentEnabled = 1;
    private int outputPhase = ElectrolyticSeparatorBlockEntity.OUTPUT_PHASE_LIQUID;

    public ElectrolyticSeparatorMenu(int syncId, @NotNull ServerPlayer player, @NotNull ElectrolyticSeparatorBlockEntity machine) {
        super(GCMenuTypes.ELECTROLYTIC_SEPARATOR, syncId, player, machine);
        machine.onMenuOpened(player);
    }

    public ElectrolyticSeparatorMenu(int syncId, @NotNull Inventory inventory, @NotNull BlockPos pos) {
        super(GCMenuTypes.ELECTROLYTIC_SEPARATOR, syncId, inventory, pos, 41, 140);
        if (this.be != null) {
            this.currentEnabled = this.be.isCurrentEnabled() ? 1 : 0;
            this.outputPhase = this.be.getOutputPhase();
            this.electrodeAmps = this.be.getElectrodeAmps();
            this.progress = this.be.getProgress();
            this.maxProgress = Math.max(1, this.be.getMaxProgress());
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
        data.registerInt(this.be::getProgress, v -> this.progress = v);
        data.registerInt(this.be::getMaxProgress, v -> this.maxProgress = Math.max(1, v));
        data.registerInt(this.be::getElectrodeAmps, v -> this.electrodeAmps = v);
        data.registerInt(this.be::getCellVoltageMv, v -> this.cellVoltageMv = v);
        data.registerInt(() -> this.be.isCurrentEnabled() ? 1 : 0, v -> this.currentEnabled = v);
        data.registerInt(this.be::getOutputPhase, v -> this.outputPhase = v);
    }

    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return this.maxProgress; }
    public int getElectrodeAmps() { return this.electrodeAmps; }
    public int getCellVoltageMv() { return this.cellVoltageMv; }
    public boolean isCurrentEnabled() { return this.currentEnabled != 0; }
    public int getOutputPhase() { return this.outputPhase; }

    public void setClientCurrentEnabled(boolean enabled) {
        this.currentEnabled = enabled ? 1 : 0;
    }

    public void setClientOutputPhase(int phase) {
        this.outputPhase = phase;
    }
}
