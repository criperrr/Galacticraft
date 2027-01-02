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
import dev.galacticraft.mod.content.block.entity.machine.RefineryBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronized menu for the {@code 2x3x2} Distillation Refinery multiblock.
 */
public class RefineryMenu extends MachineMenu<RefineryBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int distillationEnabled = 1;
    private int byproductMode = RefineryBlockEntity.BYPRODUCT_SULFUR;
    private int boilerTempC = 20;
    private int activeRefining = 0;
    private int packedPortModes = 0;

    public RefineryMenu(int syncId, @NotNull ServerPlayer player, @NotNull RefineryBlockEntity machine) {
        super(GCMenuTypes.REFINERY, syncId, player, machine);
        machine.onMenuOpened(player);
    }

    public RefineryMenu(int syncId, @NotNull Inventory inv, @NotNull BlockPos pos) {
        super(GCMenuTypes.REFINERY, syncId, inv, pos, 37, 124);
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
        data.registerInt(() -> this.be.isDistillationEnabled() ? 1 : 0, v -> this.distillationEnabled = v);
        data.registerInt(this.be::getByproductMode, v -> this.byproductMode = v);
        data.registerInt(this.be::getBoilerTempC, v -> this.boilerTempC = v);
        data.registerInt(() -> this.be.isActiveRefining() ? 1 : 0, v -> this.activeRefining = v);
        data.registerInt(this.be::getPackedPortModes, v -> this.packedPortModes = v);
    }

    public boolean isDistillationEnabled() {
        return this.distillationEnabled != 0;
    }

    public int getByproductMode() {
        return this.byproductMode;
    }

    public int getBoilerTempC() {
        return this.boilerTempC;
    }

    public boolean isActiveRefining() {
        return this.activeRefining != 0;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber, @NotNull IoPortRole fallback) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }
}
