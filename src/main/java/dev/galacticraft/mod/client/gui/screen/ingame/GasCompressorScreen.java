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

import dev.galacticraft.api.gas.GasFluid;
import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.machinelib.api.menu.MachineMenu;
import dev.galacticraft.machinelib.api.menu.Tank;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.block.entity.machine.GasCompressorBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.Fluid;

/**
 * Aerospace HUD screen for the universal Gas Compressor.
 * <p>
 * Connects the canister gas intake slot ({@link GasCompressorBlockEntity#GAS_INPUT_SLOT}) upward
 * into the universal gas manifold tank ({@link GasCompressorBlockEntity#GAS_TANK}), dynamically
 * adapts its OLED instrumentation accent and gas-formula readout to whichever {@link GasFluid}
 * is currently loaded, and mounts the target pressurized cylinder in the cutaway fill cradle.
 */
@Environment(EnvType.CLIENT)
public class GasCompressorScreen extends GCMachineScreen<GasCompressorBlockEntity, MachineMenu<GasCompressorBlockEntity>> {
    private static final int OLED_X = 54;
    private static final int OLED_Y = 18;
    private static final int OLED_W = 114;
    private static final int OLED_H = 86;

    public GasCompressorScreen(MachineMenu<GasCompressorBlockEntity> handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 192;
        this.capacitorX = 8;
        this.capacitorY = 21;
        this.capacitorHeight = 44;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == GasCompressorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == GasCompressorBlockEntity.GAS_INPUT_SLOT) {
            return GCGuiTheme.SlotRole.INPUT;
        }
        return GCGuiTheme.SlotRole.OUTPUT;
    }

    @Override
    protected boolean isSlotMounted(Slot slot) {
        return slot.index == GasCompressorBlockEntity.TANK_FILL_SLOT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        boolean active = this.isMachineActive();
        boolean alert = this.isMachineAlert();
        boolean outputFull = this.menu.state.getStatus() != null
                && this.menu.state.getStatus().getType() == dev.galacticraft.machinelib.api.machine.MachineStatus.Type.OUTPUT_FULL;

        Fluid activeGas = this.getBufferedGas();
        int accent = getGasAccentColor(activeGas);
        String gasBadge = getGasBadge(activeGas);

        // Vertical intake conduit: Canister input slot (y=70) -> Gas manifold tank (bottom y=65)
        int intakeX = this.leftPos + 37;
        graphics.fill(intakeX, this.topPos + 65, intakeX + 2, this.topPos + 70, activeGas != null ? accent : GCGuiTheme.OLED_BORDER);

        // Exact edge-to-edge gas conduit: Tank (46) -> OLED (54)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 46, this.topPos + 42, 8, accent, active, animSeconds, false);

        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        int oledBorder = outputFull ? GCGuiTheme.AMBER : (alert ? GCGuiTheme.CORAL : (active ? accent : GCGuiTheme.OLED_BORDER));
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, oledBorder, true);

        int sx = bx + 5;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.OXYGEN_COMPRESSOR, sx, sy, 104, 74);

        // Compact gas formula badge on top-left inside OLED
        int badgeBg = 0xCC0D1622;
        int badgeW = Math.max(24, Math.round(this.font.width(gasBadge) * 0.72F) + 6);
        graphics.fill(bx + 4, by + 4, bx + 4 + badgeW, by + 13, badgeBg);
        GCGuiTheme.drawOutline(graphics, bx + 4, by + 4, badgeW, 9, activeGas != null ? accent : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(gasBadge),
                bx + 4 + badgeW / 2, by + 6, activeGas != null ? accent : GCGuiTheme.TEXT_MUTED, 0.70F, 1, badgeW - 2);

        if (active) {
            int pY = sy + 30 + Math.round(Mth.sin(animSeconds * 6.5F) * 7.0F);
            graphics.fill(sx + 25, pY, sx + 43, pY + 5, 0xFFB8D4EE);
            graphics.fill(sx + 33, pY + 5, sx + 35, sy + 48, 0xFF7894B2);
            int slugX = sx + 53 + Math.floorMod(Math.round(animSeconds * 24.0F), 20);
            graphics.fill(slugX, sy + 20, slugX + 3, sy + 22, accent);
            int fh = Math.round(18.0F * (0.45F + 0.45F * ((animSeconds * 0.4F) % 1.0F)));
            graphics.fill(sx + 76, sy + 51 - fh, sx + 80, sy + 51, accent);
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 56.0F, sy + 46.0F, 3.8F, active ? -0.45F : -2.3F, accent);

        int statusColor = active ? accent : (outputFull ? GCGuiTheme.AMBER : (alert ? GCGuiTheme.CORAL : GCGuiTheme.TEXT_MUTED));
        GCGuiTheme.drawScaledText(graphics, this.font, this.menu.state.getStatusText(this.menu.redstoneMode),
                bx + OLED_W / 2, by + 76, statusColor, 0.72F, 1, OLED_W - 8);
    }

    private Fluid getBufferedGas() {
        if (this.menu.tanks.size() <= GasCompressorBlockEntity.GAS_TANK) {
            return null;
        }
        Tank tank = this.menu.tanks.get(GasCompressorBlockEntity.GAS_TANK);
        if (tank.getAmount() <= 0L) {
            return null;
        }
        FluidVariant variant = tank.createVariant();
        return variant.isBlank() ? null : variant.getFluid();
    }

    private static int getGasAccentColor(Fluid gas) {
        if (gas == Gases.NITROGEN) {
            return 0xFF60B5FF;
        }
        if (gas == Gases.OXYGEN) {
            return GCGuiTheme.CYAN;
        }
        if (gas == Gases.HYDROGEN || gas == Gases.METHANE) {
            return GCGuiTheme.AMBER;
        }
        if (gas == Gases.HELIUM || gas == Gases.HELIUM_3 || gas == Gases.XENON) {
            return 0xFFA88BFF;
        }
        return GCGuiTheme.EMERALD;
    }

    private static String getGasBadge(Fluid gas) {
        if (gas instanceof GasFluid gasFluid) {
            return gasFluid.getSymbol();
        }
        return "GAS";
    }
}
