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
import dev.galacticraft.mod.content.block.entity.machine.WaterPurifierBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class WaterPurifierMenu extends MachineMenu<WaterPurifierBlockEntity> {
    private int progress;
    private int maxProgress = 60;
    private int tdsInputPpm;
    private int tdsOutputDeciPpm;
    private int roPressureDeciBar;
    private int filterTier;
    private int filterIntegrityPct;

    public WaterPurifierMenu(int syncId, @NotNull ServerPlayer player, @NotNull WaterPurifierBlockEntity machine) {
        super(GCMenuTypes.WATER_PURIFIER, syncId, player, machine);
    }

    public WaterPurifierMenu(int syncId, @NotNull Inventory inventory, @NotNull BlockPos pos) {
        super(GCMenuTypes.WATER_PURIFIER, syncId, inventory, pos, 30, 118);
    }

    @Override
    public void registerData(@NotNull MenuData data) {
        super.registerData(data);
        data.registerInt(this.be::getProgress, this::setProgress);
        data.registerInt(this.be::getMaxProgress, this::setMaxProgress);
        data.registerInt(this.be::getTdsInputPpm, this::setTdsInputPpm);
        data.registerInt(this.be::getTdsOutputDeciPpm, this::setTdsOutputDeciPpm);
        data.registerInt(this.be::getRoPressureDeciBar, this::setRoPressureDeciBar);
        data.registerInt(this.be::getFilterTier, this::setFilterTier);
        data.registerInt(this.be::getFilterIntegrityPct, this::setFilterIntegrityPct);
    }

    public int getProgress() {
        return this.progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public int getMaxProgress() {
        return this.maxProgress;
    }

    public void setMaxProgress(int maxProgress) {
        this.maxProgress = Math.max(1, maxProgress);
    }

    public int getTdsInputPpm() {
        return this.tdsInputPpm;
    }

    public void setTdsInputPpm(int tdsInputPpm) {
        this.tdsInputPpm = tdsInputPpm;
    }

    public int getTdsOutputDeciPpm() {
        return this.tdsOutputDeciPpm;
    }

    public void setTdsOutputDeciPpm(int tdsOutputDeciPpm) {
        this.tdsOutputDeciPpm = tdsOutputDeciPpm;
    }

    public int getRoPressureDeciBar() {
        return this.roPressureDeciBar;
    }

    public void setRoPressureDeciBar(int roPressureDeciBar) {
        this.roPressureDeciBar = roPressureDeciBar;
    }

    public int getFilterTier() {
        return this.filterTier;
    }

    public void setFilterTier(int filterTier) {
        this.filterTier = filterTier;
    }

    public int getFilterIntegrityPct() {
        return this.filterIntegrityPct;
    }

    public void setFilterIntegrityPct(int filterIntegrityPct) {
        this.filterIntegrityPct = filterIntegrityPct;
    }
}
