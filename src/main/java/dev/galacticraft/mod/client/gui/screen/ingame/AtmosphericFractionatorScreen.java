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

import dev.galacticraft.api.gas.Gases;
import dev.galacticraft.mod.client.gui.screen.base.GCMachineScreen;
import dev.galacticraft.mod.client.gui.theme.GCGuiSprites;
import dev.galacticraft.mod.client.gui.theme.GCGuiTheme;
import dev.galacticraft.mod.content.GCFluids;
import dev.galacticraft.mod.content.block.entity.machine.AtmosphericFractionatorBlockEntity;
import dev.galacticraft.mod.screen.AtmosphericFractionatorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/**
 * Modernized aerospace screen for the Atmospheric Fractionator featuring the 1:1 uncropped
 * 4-tray cryogenic distillation column sprite, spinning 5-blade atmospheric intake turbine,
 * pulsing gas trays, analog intake needle, and all 4 real output gas tanks connected by pipes.
 */
@Environment(EnvType.CLIENT)
public class AtmosphericFractionatorScreen extends GCMachineScreen<AtmosphericFractionatorBlockEntity, AtmosphericFractionatorMenu> {
    private static final int OLED_X = 24;
    private static final int OLED_Y = 19;
    private static final int OLED_W = 108;
    private static final int OLED_H = 93;
    private static final int[] TANK_X = {138, 160, 182, 204};
    private static final int[] SPECTRUM_COLORS = {0xFF84A2FF, 0xFF48E8FF, 0xFFB0BCCF, 0xFFC494FF};

    public AtmosphericFractionatorScreen(AtmosphericFractionatorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 226;
        this.imageHeight = 204;
        this.capacitorX = 5;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        return slot.index == AtmosphericFractionatorBlockEntity.CHARGE_SLOT ? GCGuiTheme.SlotRole.ENERGY : GCGuiTheme.SlotRole.OUTPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int planetCode = this.menu.getPlanetCode();
        int pressureMilli = this.menu.getPressureMilliAtm();
        int intakePct = this.menu.getIntakePressurePct();
        boolean vacuum = planetCode == AtmosphericFractionatorBlockEntity.PLANET_VACUUM;
        boolean spinning = !vacuum && intakePct > 0;

        // Pass 1: Behind-tank pipes connecting all 4 cryogenic trays to ALL 4 real output gas tanks
        int[] pipeY = {34, 44, 54, 64};
        for (int i = 0; i < 4; i++) {
            GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + OLED_X + OLED_W, this.topPos + pipeY[i], TANK_X[i] - (OLED_X + OLED_W), SPECTRUM_COLORS[i], spinning, animSeconds, false);
        }

        // Center Atmospheric Cryogenic Fractionation Tower OLED
        int bx = this.leftPos + OLED_X;
        int by = this.topPos + OLED_Y;
        GCGuiTheme.drawOledPanel(graphics, bx, by, OLED_W, OLED_H, vacuum ? GCGuiTheme.CORAL : (spinning ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER), true);

        // 1:1 uncropped 106x74 cryogenic distillation tower sprite
        int sx = bx + 1;
        int sy = by + 1;
        GCGuiTheme.drawBlendedSprite(graphics, GCGuiSprites.ATMO_FRACTIONATOR, sx, sy, 106, 74);

        // Spinning 5-blade intake rotor + 4 active cryogenic separation trays + analog pressure needle
        GCGuiTheme.drawSpinnerBlades(graphics, sx + 18.0F, sy + 36.0F, 5, 8.5F, spinning ? animSeconds * 6.5F : 0.2F, 0xFF9CE8FF, 0xFF4C80A6, 0xFFE6F6FF);
        if (spinning) {
            int[] trayY = {11, 22, 33, 44};
            for (int idx = 0; idx < 4; idx++) {
                int col = SPECTRUM_COLORS[idx];
                int ty = sy + trayY[idx];
                graphics.fill(sx + 50, ty + 2, sx + 70, ty + 6, (0x44 << 24) | (col & 0x00FFFFFF));
                int px1 = sx + 51 + Math.floorMod(Math.round(animSeconds * 16.0F + idx * 5), 16);
                int px2 = sx + 79 + Math.floorMod(Math.round(animSeconds * 18.0F + idx * 4), 18);
                graphics.fill(px1, ty + 3, px1 + 3, ty + 5, col);
                graphics.fill(px2, ty + 4, px2 + 3, ty + 6, col);
            }
        }
        GCGuiTheme.drawDialNeedle(graphics, sx + 18.0F, sy + 58.0F, 3.0F, spinning ? (-2.3F + (intakePct / 100.0F) * 1.65F) : -2.3F, GCGuiTheme.CYAN);

        // Clean planet/pressure/intake telemetry strip strictly below the 74px sprite
        String planetName = getPlanetShortName(planetCode);
        String pressureStr = formatPressure(pressureMilli, vacuum);
        String summary = vacuum ? "VACUUM • NO ATMO" : (planetName + " • " + pressureStr + " • " + intakePct + "%");
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(summary), bx + OLED_W / 2, by + 77, vacuum ? GCGuiTheme.CORAL : GCGuiTheme.CYAN, 0.65F, 1, OLED_W - 6);

        int barX = bx + 6;
        int barY = by + 86;
        int barW = OLED_W - 12;
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF0E1520);
        int cycFill = Mth.clamp((int) ((float) this.menu.getProgress() / (float) AtmosphericFractionatorBlockEntity.CYCLE_TICKS * barW), 0, barW);
        if (cycFill > 0 && !vacuum) {
            graphics.fillGradient(barX, barY, barX + cycFill, barY + 3, GCGuiTheme.EMERALD, GCGuiTheme.CYAN);
        }

        // Dynamic gas channel labels directly beneath all 4 output gas tanks
        for (int ch = 0; ch < 4; ch++) {
            String sym = getFluidShortSymbol(this.menu.getChannelFluidId(ch));
            if (sym.isEmpty()) {
                sym = "G" + (ch + 1);
            }
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(sym), this.leftPos + TANK_X[ch] + 8, this.topPos + 97, SPECTRUM_COLORS[ch], 0.68F, 1, 18);
        }

        // Rich hover tooltip on atmospheric tower OLED
        if (mouseIn(mouseX, mouseY, bx, by, OLED_W, OLED_H)) {
            if (vacuum) {
                this.setTooltipForNextRenderPass(List.of(
                        Component.literal("No Planetary Atmosphere").withStyle(ChatFormatting.RED).getVisualOrderText(),
                        Component.literal("Vacuum body detected (0.000 atm)").withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                        Component.literal("Deploy on Earth, Mars, Venus, or Gas Giants").withStyle(ChatFormatting.DARK_GRAY).getVisualOrderText()
                ));
            } else {
                this.setTooltipForNextRenderPass(List.of(
                        Component.literal("Atmospheric Spectrograph: " + planetName).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                        Component.literal("Ambient Pressure: " + formatPressureLong(pressureMilli)).withStyle(ChatFormatting.GRAY).getVisualOrderText(),
                        Component.literal("Turbine Intake: " + intakePct + "% | 100 GJ/t").withStyle(ChatFormatting.GREEN).getVisualOrderText()
                ));
            }
        } else {
            for (int ch = 0; ch < 4; ch++) {
                int slotIdx = AtmosphericFractionatorBlockEntity.CANISTER_SLOT_0 + ch;
                if (this.menu.itemStorage.slot(slotIdx).isEmpty()
                        && mouseIn(mouseX, mouseY, this.leftPos + TANK_X[ch] - 1, this.topPos + 75, 18, 18)) {
                    String sym = getFluidShortSymbol(this.menu.getChannelFluidId(ch));
                    String gasLabel = sym.isEmpty() ? "Channel " + (ch + 1) : sym + " Output";
                    this.setTooltipForNextRenderPass(List.of(
                            Component.literal(gasLabel + " Drain").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                            Component.literal("Insert Empty Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
                    ));
                    break;
                }
            }
        }
    }

    private static String getPlanetShortName(int code) {
        return switch (code) {
            case AtmosphericFractionatorBlockEntity.PLANET_EARTH -> "EARTH";
            case AtmosphericFractionatorBlockEntity.PLANET_MARS -> "MARS";
            case AtmosphericFractionatorBlockEntity.PLANET_VENUS -> "VENUS";
            case AtmosphericFractionatorBlockEntity.PLANET_JUPITER -> "JUPITER";
            case AtmosphericFractionatorBlockEntity.PLANET_SATURN -> "SATURN";
            case AtmosphericFractionatorBlockEntity.PLANET_URANUS -> "URANUS";
            case AtmosphericFractionatorBlockEntity.PLANET_NEPTUNE -> "NEPTUNE";
            case AtmosphericFractionatorBlockEntity.PLANET_TITAN -> "TITAN";
            case AtmosphericFractionatorBlockEntity.PLANET_EXO -> "EXO-ATM";
            default -> "VACUUM";
        };
    }

    private static String getPlanetBadge(int code) {
        return switch (code) {
            case AtmosphericFractionatorBlockEntity.PLANET_EARTH -> "N2/O2";
            case AtmosphericFractionatorBlockEntity.PLANET_MARS -> "95% CO2";
            case AtmosphericFractionatorBlockEntity.PLANET_VENUS -> "H2SO4+";
            case AtmosphericFractionatorBlockEntity.PLANET_JUPITER -> "H2/3He";
            case AtmosphericFractionatorBlockEntity.PLANET_SATURN -> "3.5x 3He";
            case AtmosphericFractionatorBlockEntity.PLANET_URANUS -> "CH4/3He";
            case AtmosphericFractionatorBlockEntity.PLANET_NEPTUNE -> "Xe MAX";
            case AtmosphericFractionatorBlockEntity.PLANET_TITAN -> "N2/CH4";
            case AtmosphericFractionatorBlockEntity.PLANET_EXO -> "ACTIVE";
            default -> "NO ATM";
        };
    }

    private static String formatPressure(int milliAtm, boolean vacuum) {
        if (vacuum || milliAtm <= 0) {
            return "0.00a";
        }
        if (milliAtm >= 100_000) {
            return String.format("%.0fa", milliAtm / 1000.0F);
        }
        if (milliAtm >= 10_000) {
            return String.format("%.1fa", milliAtm / 1000.0F);
        }
        if (milliAtm >= 1_000) {
            return String.format("%.2fa", milliAtm / 1000.0F);
        }
        return String.format("%.3fa", milliAtm / 1000.0F);
    }

    private static String formatPressureLong(int milliAtm) {
        return String.format("%.3f atm", milliAtm / 1000.0F);
    }

    private static String getFluidShortSymbol(int fluidId) {
        if (fluidId < 0) {
            return "";
        }
        Fluid fluid = BuiltInRegistries.FLUID.byId(fluidId);
        if (fluid == Fluids.EMPTY) {
            return "";
        }
        if (fluid == Gases.CARBON_DIOXIDE) return "CO2";
        if (fluid == Gases.NITROGEN) return "N2";
        if (fluid == Gases.OXYGEN) return "O2";
        if (fluid == Gases.ARGON) return "Ar";
        if (fluid == Gases.HYDROGEN) return "H2";
        if (fluid == Gases.HELIUM_3) return "3He";
        if (fluid == Gases.HELIUM) return "He";
        if (fluid == Gases.METHANE) return "CH4";
        if (fluid == Gases.XENON) return "Xe";
        if (fluid == Gases.CARBON_MONOXIDE) return "CO";
        if (fluid == GCFluids.SULFURIC_ACID) return "H2SO4";
        return "GAS";
    }
}
