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

import dev.galacticraft.mod.Galacticraft;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.CoalGeneratorBlockEntity;
import dev.galacticraft.mod.screen.CoalGeneratorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Modernized aerospace screen for the Coal Generator featuring the firebrick combustion furnace
 * with the coal slot mounted directly on the firebox grate, volumetric dancing flame, spinning
 * 6-blade dynamo rotor, and animated energy conduit into the right-hand capacitor.
 */
@Environment(EnvType.CLIENT)
public class CoalGeneratorScreen extends GCMachineScreen<CoalGeneratorBlockEntity, CoalGeneratorMenu> {
    private static final int OLED_X = 10;
    private static final int OLED_Y = 20;
    private static final int OLED_W = 132;
    private static final int OLED_H = 68;

    public CoalGeneratorScreen(CoalGeneratorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
        this.capacitorX = 150;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == CoalGeneratorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == CoalGeneratorBlockEntity.INPUT_SLOT) {
            return GCGuiTheme.SlotRole.FUEL;
        }
        return super.getSlotRole(slot);
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == CoalGeneratorBlockEntity.INPUT_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int fuelLength = this.menu.getFuelLength();
        int fuelTime = this.menu.getFuelTime();
        boolean burning = fuelLength > 0 && fuelTime < fuelLength;
        boolean alert = this.isMachineAlert();

        // Exact edge-to-edge energy conduit from OLED right edge (142) to capacitor left edge (150)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + 41, 8, GCGuiTheme.AMBER_HOT, burning, animSeconds, false);

        // Central recessed Dark-OLED housing furnace + dynamo
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int borderColor = alert ? GCGuiTheme.CORAL : (burning ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, borderColor, true);

        int sx = bx + 12;
        int sy = by + 1;
        graphics.blit(GCGuiSprites.COAL_PROCESS, sx, sy, 0, 0, 108, 66, 108, 66);

        // Volumetric combustion flame dancing directly above the mounted coal firebox slot
        if (burning) {
            float burnFraction = Mth.clamp(1.0F - (float) fuelTime / (float) fuelLength, 0.15F, 1.0F);
            graphics.fill(sx + 15, sy + 14, sx + 35, sy + 48, 0x2EFF6E18);
            int flameH = Math.max(4, Math.round((10.0F + Mth.sin(animSeconds * 11.0F) * 2.8F) * (0.55F + 0.45F * burnFraction)));
            int baseY = sy + 30;
            graphics.fill(sx + 18, baseY - flameH, sx + 32, baseY, 0xFFDE4E12);
            int midH = Math.max(3, flameH - 3);
            graphics.fill(sx + 20, baseY - midH, sx + 30, baseY, 0xFFF5A623);
            int coreH = Math.max(2, flameH - 6);
            graphics.fill(sx + 22, baseY - coreH, sx + 28, baseY, 0xFFFFF29C);

            // Live hot exhaust spark packet travelling toward the steam turbine
            int sparkX = sx + 48 + Math.floorMod(Math.round(animSeconds * 22.0F), 12);
            graphics.fill(sparkX, sy + 19, sparkX + 3, sy + 21, 0xFFFFCC66);
        }

        // Spinning 6-blade dynamo rotor
        float rotorAngle = burning ? animSeconds * 6.0F : 0.2F;
        GCGuiTheme.drawRotatedSprite(graphics, GCGuiSprites.TURBINE_ROTOR, sx + 83.5F, sy + 33.5F, 24, 24, rotorAngle);

        // Bottom live OLED telemetry
        int tempC = burning ? 840 : 22;
        long genRate = burning ? Galacticraft.CONFIG.coalGeneratorEnergyProductionRate() : 0L;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(tempC + "\u00B0C"), bx + 7, by + 58, burning ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.78F, 0);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal((genRate > 0 ? "+" : "") + genRate + " gJ/t"), bx + OLED_W - 6, by + 58, burning ? GCGuiTheme.EMERALD : GCGuiTheme.TEXT_MUTED, 0.78F, 2);
    }
}
