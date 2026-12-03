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

import com.mojang.blaze3d.systems.RenderSystem;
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
 * Modernized aerospace screen for the Oxygen Sealer featuring a cutaway pressurized space
 * habitat room that glows emerald when hermetically sealed or flashes coral on hull breach,
 * plus a live seal-recheck timer bar.
 */
@Environment(EnvType.CLIENT)
public class OxygenSealerScreen extends GCMachineScreen<OxygenSealerBlockEntity, OxygenSealerMenu> {
    private static final int OLED_X = 52;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 116;
    private static final int OLED_H = 74;

    public OxygenSealerScreen(OxygenSealerMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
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
        int sy = by;
        RenderSystem.enableBlend();
        graphics.blit(GCGuiSprites.OXYGEN_SEALER, sx, sy, 0, 0, 106, 74, 106, 74);
        RenderSystem.disableBlend();

        // Habitat room pressurized atmosphere / breach tint overlay
        if (sealed) {
            graphics.fill(sx + 48, sy + 18, sx + 92, sy + 50, 0x2A3AD984);
            for (int i = 0; i < 4; i++) {
                int px = sx + 48 + Math.floorMod(Math.round(animSeconds * 14.0F + i * 11), 40);
                graphics.fill(px, sy + 24 + i * 6, px + 3, sy + 25 + i * 6, 0xAA7AF5FF);
            }
        } else if (alert) {
            int alpha = Math.round(35 + 35 * (0.5F + 0.5F * Mth.sin(animSeconds * 7.0F)));
            graphics.fill(sx + 48, sy + 18, sx + 92, sy + 50, (alpha << 24) | 0xF25C5C);
        }

        // Live seal status + recheck progress bar
        Component statusText = status != null ? status.getText() : this.menu.state.getStatusText(this.menu.redstoneMode);
        GCGuiTheme.drawScaledText(graphics, this.font, statusText, bx + OLED_W / 2, by + 57, sealed ? GCGuiTheme.EMERALD : (alert ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_MUTED), 0.72F, 1, OLED_W - 8);

        if (!blocked) {
            float frac = Mth.clamp((float) this.menu.sealTickTime / (float) OxygenSealerBlockEntity.SEAL_CHECK_TIME, 0.0F, 1.0F);
            int barX = bx + 10;
            int barY = by + 66;
            int barW = OLED_W - 20;
            graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF141E2B);
            graphics.fill(barX, barY, barX + Math.round(barW * frac), barY + 3, sealed ? GCGuiTheme.EMERALD : GCGuiTheme.AMBER);
        }
    }
}
