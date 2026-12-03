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

import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.CargoLoaderBlockEntity;
import dev.galacticraft.mod.screen.CargoLoaderMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Cargo Loader featuring a recessed Dark-OLED gantry
 * status console, animated loading telemetry bar, and docked rocket cargo occupancy readout.
 */
@Environment(EnvType.CLIENT)
public class CargoLoaderScreen extends GCMachineScreen<CargoLoaderBlockEntity, CargoLoaderMenu> {
    public CargoLoaderScreen(CargoLoaderMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.capacitorX = 8;
        this.capacitorY = 17;
        this.capacitorHeight = 42;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == CargoLoaderBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.menu.rocketPresent && this.isMachineActive();

        // Exact energy conduit Cap (24) -> Gantry Console OLED (32)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 36, 8, GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = this.leftPos + 32;
        int by = this.topPos + 61;
        int bw = 136;
        int bh = 18;
        int accent = this.menu.rocketPresent ? GCGuiTheme.CYAN : (this.menu.padLinked ? GCGuiTheme.AMBER : GCGuiTheme.CORAL);
        GCGuiTheme.drawOledPanel(graphics, bx, by, bw, bh, accent, false);
        GCGuiTheme.drawStatusLed(graphics, bx + 5, by + 7, accent, animSeconds);

        String label;
        if (this.menu.rocketPresent) {
            label = "CARGO BAY  " + this.menu.rocketOccupiedSlots + "/" + this.menu.rocketTotalSlots;
        } else if (this.menu.padLinked) {
            label = "PAD LINKED - WAITING";
        } else {
            label = "NO LAUNCH PAD LINKED";
        }
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(label), bx + 14, by + 5, accent, 0.76F, 0, bw - 20);

        if (this.menu.rocketPresent && this.menu.rocketTotalSlots > 0) {
            float fill = Mth.clamp((float) this.menu.rocketOccupiedSlots / (float) this.menu.rocketTotalSlots, 0.0F, 1.0F);
            graphics.fill(bx + 14, by + 13, bx + bw - 6, by + 15, 0xFF0E1520);
            graphics.fill(bx + 14, by + 13, bx + 14 + Math.round((bw - 20) * fill), by + 15, GCGuiTheme.CYAN);
        }
    }
}
