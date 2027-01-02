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
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
import dev.galacticraft.mod.content.block.multiblock.industrial.IndustrialMenuOpenAnimator;
import dev.galacticraft.mod.content.block.multiblock.industrial.IoPortRole;
import dev.galacticraft.mod.content.block.multiblock.industrial.MultiblockPortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Synchronized menu for the {@code 3x2x2} Sabatier Chemical Reactor multiblock ({@code 232x220}).
 */
public class SabatierChemicalReactorMenu extends MachineMenu<SabatierChemicalReactorBlockEntity> implements IndustrialMenuOpenAnimator.BoundMenu {
    private int progress = 0;
    private int maxProgress = 40;
    private int temperatureC = SabatierChemicalReactorBlockEntity.AMBIENT_TEMP_C;
    private int targetTempC = 350;
    private int activeReactionId = SabatierChemicalReactorBlockEntity.REACTION_NONE;
    private int catalystTier = SabatierChemicalReactorBlockEntity.CATALYST_NONE;
    private int reactorEnabled = 1;
    private int packedPortModes = 0;

    public SabatierChemicalReactorMenu(int syncId, @NotNull ServerPlayer player, @NotNull SabatierChemicalReactorBlockEntity machine) {
        super(GCMenuTypes.SABATIER_CHEMICAL_REACTOR, syncId, player, machine);
        machine.onMenuOpened(player);
    }

    public SabatierChemicalReactorMenu(int syncId, @NotNull Inventory inventory, @NotNull BlockPos pos) {
        super(GCMenuTypes.SABATIER_CHEMICAL_REACTOR, syncId, inventory, pos, 35, 139);
        if (this.be != null) {
            this.progress = this.be.getProgress();
            this.maxProgress = Math.max(1, this.be.getMaxProgress());
            this.temperatureC = this.be.getTemperatureC();
            this.targetTempC = this.be.getTargetTempC();
            this.activeReactionId = this.be.getActiveReactionId();
            this.catalystTier = this.be.getCatalystTier();
            this.reactorEnabled = this.be.isReactorEnabled() ? 1 : 0;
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
        data.registerInt(this.be::getProgress, v -> this.progress = v);
        data.registerInt(this.be::getMaxProgress, v -> this.maxProgress = Math.max(1, v));
        data.registerInt(this.be::getTemperatureC, v -> this.temperatureC = v);
        data.registerInt(this.be::getTargetTempC, v -> this.targetTempC = v);
        data.registerInt(this.be::getActiveReactionId, v -> this.activeReactionId = v);
        data.registerInt(this.be::getCatalystTier, v -> this.catalystTier = v);
        data.registerInt(() -> this.be.isReactorEnabled() ? 1 : 0, v -> this.reactorEnabled = v);
        data.registerInt(this.be::getPackedPortModes, v -> this.packedPortModes = v);
    }

    public int getProgress() { return this.progress; }
    public int getMaxProgress() { return this.maxProgress; }
    public int getTemperatureC() { return this.temperatureC; }
    public int getTargetTempC() { return this.targetTempC; }
    public int getActiveReactionId() { return this.activeReactionId; }
    public int getCatalystTier() { return this.catalystTier; }
    public boolean isReactorEnabled() { return this.reactorEnabled != 0; }

    public void setClientReactorEnabled(boolean enabled) {
        this.reactorEnabled = enabled ? 1 : 0;
    }

    public @NotNull MultiblockPortMode getPortMode(int portNumber, @NotNull IoPortRole fallback) {
        return MultiblockPortMode.unpackMode(this.packedPortModes, portNumber, fallback);
    }
}
