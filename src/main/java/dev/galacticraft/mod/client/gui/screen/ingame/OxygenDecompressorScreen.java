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
import dev.galacticraft.mod.content.block.entity.machine.OxygenDecompressorBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Oxygen Decompressor featuring the 1:1 uncropped two-stage
 * brass regulator sprite, mounted scuba cradle, draining O2 indicator, dual analog pressure
 * needles, and reverse-flow O2 conduit to the storage tank.
 */
@Environment(EnvType.CLIENT)
public class OxygenDecompressorScreen extends GCMachineScreen<OxygenDecompressorBlockEntity, MachineMenu<OxygenDecompressorBlockEntity>> {
    private static final int OLED_X = 54;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 114;
    private static final int OLED_H = 86;

    public OxygenDecompressorScreen(MachineMenu<OxygenDecompressorBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == OxygenDecompressorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == OxygenDecompressorBlockEntity.OXYGEN_INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge reverse O2 conduit: OLED (54) -> Tank (46)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 42, 8, GCGuiTheme.CYAN, active, animSeconds, true);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (active ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        int sx = bx + 5;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_DECOMPRESSOR, sx, sy, 104, 74);

        if (active) {
            int fh = Math.round(18.0F * (0.9F - 0.55F * ((animSeconds * 0.35F) % 1.0F)));
            graphics.fill(sx + 22, sy + 51 - fh, sx + 26, sy + 51, 0xFF58E4FF);
            graphics.fill(sx + 52, sy + 32, sx + 64, sy + 44, 0x3848DAFF);
            int slugX = sx + 74 + Math.floorMod(Math.round(animSeconds * 22.0F), 22);
            graphics.fill(slugX, sy + 36, slugX + 4, sy + 38, 0xFF92F6FF);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 51.0F, sy + 16.0F, 3.8F, active ? -1.2F : -2.3F, GCGuiTheme.AMBER_HOT);
        GCGuiTheme.drawDialNeedle(graphics, sx + 66.0F, sy + 16.0F, 3.8F, active ? -0.7F : -2.3F, GCGuiTheme.EMERALD);

        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W / 2, by + 76, active ? GCGuiTheme.CYAN : GCGuiTheme.TEXT_MUTED, 0.72F, 1, OLED_W - 8);
    }
}
