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

import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenCompressorBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Oxygen Compressor featuring the 1:1 uncropped cutaway
 * piston compressor sprite, reciprocating compression piston, intercooler gas pulse, analog
 * pressure needle, and mounted scuba canister cradle.
 */
@Environment(EnvType.CLIENT)
public class OxygenCompressorScreen extends GCMachineScreen<OxygenCompressorBlockEntity, MachineMenu<OxygenCompressorBlockEntity>> {
    private static final int OLED_X = 54;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 114;
    private static final int OLED_H = 86;

    public OxygenCompressorScreen(MachineMenu<OxygenCompressorBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == OxygenCompressorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        return GCGuiTheme.SlotRole.OUTPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == OxygenCompressorBlockEntity.OXYGEN_OUTPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge O2 conduit: Tank (46) -> OLED (54)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 42, 8, GCGuiTheme.CYAN, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        int sx = bx + 5;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_COMPRESSOR, sx, sy, 104, 74);

        if (active) {
            int pY = sy + 30 + Math.round(Mth.sin(animSeconds * 6.0F) * 7.0F);
            graphics.fill(sx + 25, pY, sx + 43, pY + 5, 0xFFB8D4EE);
            graphics.fill(sx + 33, pY + 5, sx + 35, sy + 48, 0xFF7894B2);
            int slugX = sx + 53 + Math.floorMod(Math.round(animSeconds * 24.0F), 20);
            graphics.fill(slugX, sy + 20, slugX + 3, sy + 22, 0xFF92F6FF);
            int fh = Math.round(18.0F * (0.45F + 0.45F * ((animSeconds * 0.4F) % 1.0F)));
            graphics.fill(sx + 76, sy + 51 - fh, sx + 80, sy + 51, 0xFF58E4FF);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 56.0F, sy + 46.0F, 3.8F, active ? -0.5F : -2.3F, GCGuiTheme.CYAN);

        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W / 2, by + 76, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 8);
    }
}
