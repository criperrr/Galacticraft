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

@Environment(EnvType.CLIENT)
public class AtmosphericFractionatorScreen extends GCMachineScreen<AtmosphericFractionatorBlockEntity, AtmosphericFractionatorMenu> {
    private static final int[] TANK_X = {80, 104, 128, 152};
    private static final int[] SPECTRUM_COLORS = {0xFF5CE0FF, 0xFF68F5B2, 0xFFF2C854, 0xFFBB84FF};

    public AtmosphericFractionatorScreen(AtmosphericFractionatorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.capacitorX = 8;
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

        // Connected manifold conduits linking Spectrograph OLED (74) across ALL 4 cryogenic tanks (80, 104, 128, 152)
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 74, this.topPos + 44, 6, SPECTRUM_COLORS[0], spinning, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 96, this.topPos + 44, 8, SPECTRUM_COLORS[1], spinning, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 120, this.topPos + 44, 8, SPECTRUM_COLORS[2], spinning, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 144, this.topPos + 44, 8, SPECTRUM_COLORS[3], spinning, animSeconds, false);

        // Planetary Spectrograph OLED (x=28..74, y=21..71)
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 28, this.topPos + 21, 46, 50, vacuum ? GCGuiTheme.CORAL : (spinning ? GCGuiTheme.EMERALD : GCGuiTheme.OLED_BORDER), true);
        int oledX = this.leftPos + 31;
        int oledY = this.topPos + 24;
        String planetName = getPlanetShortName(planetCode);
        int nameColor = vacuum ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD;
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(planetName), oledX + 1, oledY, nameColor, 0.78F, 0, 40);

        String pressureStr = formatPressure(pressureMilli, vacuum);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(pressureStr), oledX + 1, oledY + 10, vacuum ? GCGuiTheme.CORAL : GCGuiTheme.CYAN, 0.72F, 0, 40);

        // Pause-safe spinning radial intake turbine fan
        int cx = oledX + 10;
        int cy = oledY + 31;
        GCGuiTheme.drawOledPanel(graphics, cx - 7, cy - 7, 15, 15, vacuum ? GCGuiTheme.CORAL : GCGuiTheme.OLED_BORDER, false);
        float angle = spinning ? animSeconds * (5.0F + intakePct * 0.1F) : 0.0F;
        int bladeColor = vacuum ? 0xFF5A3232 : (spinning ? GCGuiTheme.CYAN : 0xFF56687A);
        for (int b = 0; b < 4; b++) {
            float a = angle + b * Mth.HALF_PI;
            for (int r = 2; r <= 5; r++) {
                int px = cx + Math.round(Mth.cos(a) * r);
                int py = cy + Math.round(Mth.sin(a) * r);
                graphics.fill(px, py, px + 1, py + 1, bladeColor);
            }
        }
        graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, spinning ? GCGuiTheme.EMERALD : 0xFF4C5B6B);

        // Live 4-channel gas spectrum equalizer bars
        int eqBaseY = oledY + 39;
        for (int ch = 0; ch < 4; ch++) {
            int fluidId = this.menu.getChannelFluidId(ch);
            int bx = oledX + 21 + ch * 5;
            graphics.fill(bx, eqBaseY - 15, bx + 3, eqBaseY, 0xFF141E2C);
            if (!vacuum && fluidId >= 0) {
                int baseH = switch (ch) {
                    case 0 -> 13;
                    case 1 -> 9;
                    case 2 -> 6;
                    default -> 4;
                };
                int pulse = spinning ? Math.round(Mth.sin(animSeconds * 9.0F + ch * 1.4F) * 2.0F) : 0;
                int barH = Mth.clamp(spinning ? baseH + pulse : Math.max(2, baseH / 2), 2, 15);
                graphics.fill(bx, eqBaseY - barH, bx + 3, eqBaseY, SPECTRUM_COLORS[ch]);
            }
        }

        // Intake compressor pressure bar
        int barX = this.leftPos + 29;
        int barY = this.topPos + 74;
        int barW = 44;
        int barH = 6;
        GCGuiTheme.drawOledPanel(graphics, barX - 1, barY - 1, barW + 2, barH + 2, GCGuiTheme.OLED_BORDER, false);
        int pFill = Mth.clamp((int) ((float) intakePct / 100.0F * barW), 0, barW);
        if (pFill > 0 && !vacuum) {
            graphics.fillGradient(barX, barY, barX + pFill, barY + barH, GCGuiTheme.EMERALD, 0xFF1A9E8F);
        } else if (vacuum) {
            graphics.fill(barX, barY, barX + barW, barY + barH, 0x66A82424);
        }

        int cycFill = Mth.clamp((int) ((float) this.menu.getProgress() / (float) AtmosphericFractionatorBlockEntity.CYCLE_TICKS * barW), 0, barW);
        if (cycFill > 0 && !vacuum) {
            graphics.fill(barX, barY + 7, barX + cycFill, barY + 8, GCGuiTheme.CYAN);
        }

        String badge = getPlanetBadge(planetCode);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(badge), this.leftPos + 51, this.topPos + 85, vacuum ? GCGuiTheme.CORAL : GCGuiTheme.EMERALD, 0.72F, 1, 46);

        // Bottom obsidian OLED dynamic gas formula strip
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 8, this.topPos + 97, 160, 12, GCGuiTheme.OLED_BORDER, false);
        int lcdY = this.topPos + 100;
        if (vacuum) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("VACUUM - NO ATMOSPHERE"), this.leftPos + 88, lcdY, GCGuiTheme.CORAL, 0.76F, 1, 152);
        } else {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("IN:" + intakePct + "%"), this.leftPos + 12, lcdY, GCGuiTheme.EMERALD, 0.74F, 0, 56);
            for (int ch = 0; ch < 4; ch++) {
                String sym = getFluidShortSymbol(this.menu.getChannelFluidId(ch));
                if (!sym.isEmpty()) {
                    GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(sym), this.leftPos + TANK_X[ch] + 8, lcdY, SPECTRUM_COLORS[ch], 0.74F, 1, 18);
                }
            }
        }

        // Rich hover tooltip on atmospheric spectrograph OLED
        if (mouseIn(mouseX, mouseY, this.leftPos + 28, this.topPos + 22, 46, 58)) {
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
