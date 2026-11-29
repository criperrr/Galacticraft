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

package dev.galacticraft.mod.client.gui.screen.ingame;

import dev.galacticraft.machinelib.client.api.screen.MachineScreen;
import dev.galacticraft.mod.Constant;
import dev.galacticraft.mod.content.block.entity.machine.CargoUnloaderBlockEntity;
import dev.galacticraft.mod.screen.CargoUnloaderMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@Environment(EnvType.CLIENT)
public class CargoUnloaderScreen extends MachineScreen<CargoUnloaderBlockEntity, CargoUnloaderMenu> {
    public CargoUnloaderScreen(CargoUnloaderMenu handler, Inventory inv, Component title) {
        super(handler, title, Constant.ScreenTexture.CARGO_UNLOADER_SCREEN);
    }

    @Override
    protected void renderMachineBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderMachineBackground(graphics, mouseX, mouseY, delta);

        int stripX = this.leftPos + 45;
        int stripY = this.topPos + 64;
        int ledColor = this.menu.rocketPresent
                ? 0xFFF0A240
                : (this.menu.padLinked ? 0xFFE6B84C : 0xFF8C3B3B);
        graphics.fill(stripX, stripY + 2, stripX + 4, stripY + 10, ledColor);

        String label;
        int textColor;
        if (this.menu.rocketPresent) {
            label = "CARGO " + this.menu.rocketOccupiedSlots + "/" + this.menu.rocketTotalSlots;
            textColor = 0xFFF6C278;
        } else if (this.menu.padLinked) {
            label = "PAD LINKED";
            textColor = 0xFFF2C96B;
        } else {
            label = "NO PAD";
            textColor = 0xFFCC6666;
        }
        graphics.drawString(this.font, label, stripX + 8, stripY + 2, textColor, false);
    }
}
