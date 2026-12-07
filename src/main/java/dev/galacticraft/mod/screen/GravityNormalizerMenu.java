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
import dev.galacticraft.mod.content.block.entity.machine.GravityNormalizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public class GravityNormalizerMenu extends MachineMenu<GravityNormalizerBlockEntity> {
    public final BlockPos blockPos;
    public byte modeId;
    public double targetGravity;
    public double baseGravity;
    public double requestedRadius;
    public double activeRadius;
    public int activeVolume;
    public int energyCost;
    public boolean previewVisible;
    public boolean floodFillSealed;
    public boolean powerEnabled = true;

    public GravityNormalizerMenu(int syncId, Player player, GravityNormalizerBlockEntity machine) {
        super(GCMenuTypes.GRAVITY_NORMALIZER, syncId, player, machine);
        this.blockPos = machine.getBlockPos();
        this.modeId = machine.getModeId();
        this.targetGravity = machine.getTargetGravityDouble();
        this.baseGravity = machine.getBaseGravityDouble();
        this.requestedRadius = machine.getRequestedRadiusDouble();
        this.activeRadius = machine.getActiveRadiusDouble();
        this.activeVolume = machine.getActiveVolume();
        this.energyCost = machine.getEnergyCostInt();
        this.previewVisible = machine.isPreviewVisible();
        this.floodFillSealed = machine.isFloodFillSealed();
        this.powerEnabled = machine.isPowerEnabled();
    }

    public GravityNormalizerMenu(int syncId, Inventory inv, BlockPos pos) {
        super(GCMenuTypes.GRAVITY_NORMALIZER, syncId, inv, pos, 51, 124);
        this.blockPos = pos;
    }

    @Override
    public boolean isFaceLocked(@NotNull dev.galacticraft.machinelib.api.util.BlockFace face) {
        return face == dev.galacticraft.machinelib.api.util.BlockFace.TOP
                || face == dev.galacticraft.machinelib.api.util.BlockFace.FRONT;
    }

    @Override
    public void registerData(@NotNull MenuData data) {
        super.registerData(data);
        data.registerByte(this.be::getModeId, b -> this.modeId = (byte) b);
        data.registerDouble(this.be::getTargetGravityDouble, d -> this.targetGravity = d);
        data.registerDouble(this.be::getBaseGravityDouble, d -> this.baseGravity = d);
        data.registerDouble(this.be::getRequestedRadiusDouble, d -> this.requestedRadius = d);
        data.registerDouble(this.be::getActiveRadiusDouble, d -> this.activeRadius = d);
        data.registerInt(this.be::getActiveVolume, v -> this.activeVolume = v);
        data.registerInt(this.be::getEnergyCostInt, c -> this.energyCost = c);
        data.registerBoolean(this.be::isPreviewVisible, b -> this.previewVisible = b);
        data.registerBoolean(this.be::isFloodFillSealed, b -> this.floodFillSealed = b);
        data.registerBoolean(this.be::isPowerEnabled, b -> this.powerEnabled = b);
    }
}
