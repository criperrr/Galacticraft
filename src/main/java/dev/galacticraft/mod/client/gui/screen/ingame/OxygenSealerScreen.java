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

import dev.galacticraft.machinelib.api.machine.MachineStatus;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.OxygenSealerBlockEntity;
import dev.galacticraft.mod.machine.GCMachineStatuses;
import dev.galacticraft.mod.screen.OxygenSealerMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Oxygen Sealer featuring the 1:1 uncropped cutaway habitat
 * pressurization sprite, rotating 6-blade blower turbine, analog pressure needle, animated air
 * circulation / hull-breach indicator, and clean bottom seal status and recheck progress bar.
 */
@Environment(EnvType.CLIENT)
public class OxygenSealerScreen extends GCMachineScreen<OxygenSealerBlockEntity, OxygenSealerMenu> {
    private static final int OLED_X = 52;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 116;
    private static final int OLED_H = 86;

    public OxygenSealerScreen(OxygenSealerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == OxygenSealerBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        MachineStatus status = this.menu.state.getStatus();
        boolean sealed = this.isMachineActive();
        boolean blocked = status != null && status.equals(GCMachineStatuses.BLOCKED);
        boolean alert = blocked || this.isMachineAlert();

        // Exact edge-to-edge O2 conduit from Tank (46) to Sealer OLED (52)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 42, 6, GCGuiTheme.CYAN, sealed, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, alert ? GCGuiTheme.CORAL : (sealed ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);

        int sx = bx + 5;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_SEALER, sx, sy, 106, 74);

        // Rotating 6-blade pressurization blower & pressure dial needle
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 18.0F, sy + 32.0F, 6, 7.5F, sealed ? animSeconds * 7.2F : 0.2F, 0xFFA8E8FF, 0xFF4E82A8, 0xFFE6F6FF);
        GCGuiTheme.drawDialNeedle(graphics, sx + 18.0F, sy + 50.0F, 3.0F, alert ? -2.2F : (sealed ? -0.6F : -1.8F), alert ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD);

        // Habitat room pressurized atmosphere / hull breach overlay
        if (sealed) {
            graphics.fill(sx + 44, sy + 14, sx + 96, sy + 55, 0x2838D9F5);
            for (int i = 0; i < 6; i++) {
                float u = ((animSeconds * 0.9F + i * 0.17F) % 1.0F);
                int px = sx + 44 + Math.round(u * 46.0F);
                int py = sy + 32 + Math.round(Mth.sin(u * 5.0F + i) * 10.0F);
                graphics.fill(px, py, px + 3, py + 2, 0xCC94F6FF);
            }
        } else if (alert) {
            int alpha = Math.round(35 + 35 * (0.5F + 0.5F * Mth.sin(animSeconds * 7.0F)));
            graphics.fill(sx + 44, sy + 14, sx + 96, sy + 55, (alpha << 24) | 0xF25C5C);
            graphics.fill(sx + 96, sy + 22, sx + 102, sy + 30, 0xFFFF5252);
        }

        // Clean bottom status strip & seal recheck bar strictly below the 74px sprite
        Component statusText = status != null ? status.getText() : this.menu.state.getStatusText(this.menu.redstoneMode);
        GCGuiTheme.drawScaledText(graphics, this.font, statusText, bx + OLED_W / 2, by + 75, sealed ? GCGuiTheme.EMERALD : (alert ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_MUTED), 0.68F, 1, OLED_W - 8);

        if (!blocked) {
            float frac = Mth.clamp((float) this.menu.sealTickTime / (float) OxygenSealerBlockEntity.SEAL_CHECK_TIME, 0.0F, 1.0F);
            int barX = bx + 10;
            int barY = by + 82;
            int barW = OLED_W - 20;
            graphics.fill(barX, barY, barX + barW, barY + 2, 0xFF141E2B);
            graphics.fill(barX, barY, barX + Math.round(barW * frac), barY + 2, sealed ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER);
        }
    }
}
