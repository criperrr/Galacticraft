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

import dev.galacticraft.mod.content.block.entity.LandingPadTerminalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class LandingPadTerminalMenu extends AbstractContainerMenu {
    private final BlockPos terminalPos;
    private final @Nullable LandingPadTerminalBlockEntity terminal;

    public LandingPadTerminalMenu(int syncId, @NotNull Inventory playerInv, @NotNull BlockPos pos) {
        super(GCMenuTypes.LANDING_PAD_TERMINAL, syncId);
        this.terminalPos = pos.immutable();
        this.terminal = playerInv.player.level().getBlockEntity(pos) instanceof LandingPadTerminalBlockEntity be ? be : null;
    }

    public LandingPadTerminalMenu(int syncId, @NotNull Inventory playerInv, @NotNull LandingPadTerminalBlockEntity terminal) {
        super(GCMenuTypes.LANDING_PAD_TERMINAL, syncId);
        this.terminalPos = terminal.getBlockPos().immutable();
        this.terminal = terminal;
    }

    public @NotNull BlockPos getTerminalPos() {
        return this.terminalPos;
    }

    public @Nullable LandingPadTerminalBlockEntity getTerminal() {
        return this.terminal;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return this.terminal != null
                && !this.terminal.isRemoved()
                && player.distanceToSqr(this.terminalPos.getCenter()) <= 100.0;
    }
}
