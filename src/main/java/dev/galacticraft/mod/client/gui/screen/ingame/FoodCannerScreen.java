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
import dev.galacticraft.mod.content.block.entity.machine.FoodCannerBlockEntity;
import dev.galacticraft.mod.network.c2s.EjectCanPayload;
import dev.galacticraft.mod.screen.FoodCannerMenu;
import dev.galacticraft.mod.util.DrawableUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import static dev.galacticraft.mod.Constant.FoodCanner.*;

/**
 * Modernized aerospace screen for the Food Canner preserving all real can/food slots and
 * click-to-eject behavior while animating a motorized roller conveyor belt between the can
 * intake, filling chamber, and sealed output port.
 */
@Environment(EnvType.CLIENT)
public class FoodCannerScreen extends GCMachineScreen<FoodCannerBlockEntity, FoodCannerMenu> {
    public FoodCannerScreen(FoodCannerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 171;
        this.capacitorX = 8;
        this.capacitorY = 17;
        this.capacitorHeight = 46;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == FoodCannerBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == FoodCannerBlockEntity.OUTPUT_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        if (slot.index == FoodCannerBlockEntity.STORAGE_SLOT) {
            return GCGuiTheme.SlotRole.FUEL;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int progress = this.menu.getProgress();
        boolean active = progress > 0 || this.isMachineActive();

        // Recessed Dark-OLED conveyor bed behind the canning line
        int beltX = this.leftPos + 54;
        int beltY = this.topPos + 34;
        int beltW = 104;
        int beltH = 22;
        GCGuiTheme.drawOledPanel(graphics, beltX, beltY, beltW, beltH, active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER, false);

        // Motorized conveyor roller track & moving rollers
        graphics.fill(beltX + 3, beltY + 15, beltX + beltW - 3, beltY + 19, 0xFF1D2634);
        int rollerPhase = active ? Math.floorMod(Math.round(animSeconds * 20.0F), 8) : 0;
        for (int rx = beltX + 5 + rollerPhase; rx < beltX + beltW - 6; rx += 8) {
            graphics.fill(rx, beltY + 16, rx + 3, beltY + 18, active ? GCGuiTheme.CYAN : 0xFF47566B);
        }

        // Animated sealing progress beam across the conveyor
        if (progress > 0) {
            float ratio = Mth.clamp(progress / (float) MAX_PROGRESS, 0.0F, 1.0F);
            int travelW = Math.round((beltW - 8) * ratio);
            graphics.fill(beltX + 4, beltY + 4, beltX + 4 + travelW, beltY + 7, GCGuiTheme.EMERALD);
            int headX = beltX + 4 + travelW;
            graphics.fill(headX - 1, beltY + 2, headX + 2, beltY + 14, 0xCCFFE066);
        }

        // Exact edge-to-edge energy conduit from capacitor (24) to conveyor OLED (54)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 24, this.topPos + 42, 30, GCGuiTheme.AMBER_HOT, active, animSeconds, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (DrawableUtil.mouseIn(mouseX, mouseY, this.leftPos + CURRENT_X - 1, this.topPos + CURRENT_Y - 1, 18, 18)) {
            ClientPlayNetworking.send(new EjectCanPayload());
            this.playButtonSound();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
