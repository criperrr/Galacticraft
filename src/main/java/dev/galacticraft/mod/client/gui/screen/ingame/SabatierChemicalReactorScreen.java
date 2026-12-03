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
import dev.galacticraft.mod.content.block.entity.machine.SabatierChemicalReactorBlockEntity;
import dev.galacticraft.mod.screen.SabatierChemicalReactorMenu;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

@Environment(EnvType.CLIENT)
public class SabatierChemicalReactorScreen extends GCMachineScreen<SabatierChemicalReactorBlockEntity, SabatierChemicalReactorMenu> {
    public SabatierChemicalReactorScreen(SabatierChemicalReactorMenu handler, Inventory inv, Component title) {
        super(handler, title);
        this.imageWidth = 176;
        this.imageHeight = 204;
        this.capacitorX = 8;
        this.capacitorY = 22;
        this.capacitorHeight = 48;
    }

    @Override
    protected GCGuiTheme.SlotRole getSlotRole(Slot slot) {
        if (slot.index == SabatierChemicalReactorBlockEntity.CHARGE_SLOT) {
            return GCGuiTheme.SlotRole.ENERGY;
        }
        if (slot.index == SabatierChemicalReactorBlockEntity.CATALYST_SLOT) {
            return GCGuiTheme.SlotRole.UPGRADE;
        }
        if (slot.index == SabatierChemicalReactorBlockEntity.PRODUCT_A_CANISTER_SLOT || slot.index == SabatierChemicalReactorBlockEntity.PRODUCT_B_CANISTER_SLOT) {
            return GCGuiTheme.SlotRole.OUTPUT;
        }
        return GCGuiTheme.SlotRole.INPUT;
    }

    @Override
    protected void renderAerospaceContent(GuiGraphics graphics, int mouseX, int mouseY, float delta, float animSeconds) {
        int temp = this.menu.getTemperatureC();
        int targetTemp = this.menu.getTargetTempC();
        int progress = this.menu.getProgress();
        int maxProgress = Math.max(1, this.menu.getMaxProgress());
        int catTier = this.menu.getCatalystTier();
        int reactionCode = this.menu.getActiveReactionCode();
        boolean hot = temp >= targetTemp;
        boolean reacting = reactionCode != SabatierChemicalReactorBlockEntity.REACTION_STANDBY && hot;

        // Exact conduits: Left Reagents -> Core -> Right Products
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 68, this.topPos + 54, 8, GCGuiTheme.CYAN, reacting, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 120, this.topPos + 54, 8, GCGuiTheme.AMBER_HOT, reacting, animSeconds, false);
        GCGuiTheme.drawPipeFlowH(graphics, this.leftPos + 144, this.topPos + 54, 8, 0xFF58B0FF, reacting, animSeconds, false);

        // Catalyst speed multiplier badge beside CATALYST_SLOT
        int badgeX = this.leftPos + 97;
        int badgeY = this.topPos + 23;
        int badgeBorder = catTier == SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM ? GCGuiTheme.AMBER_HOT
                : (catTier == SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM ? GCGuiTheme.CYAN : GCGuiTheme.OLED_BORDER);
        GCGuiTheme.drawOledPanel(graphics, badgeX, badgeY, 26, 16, badgeBorder, false);
        String catLabel = switch (catTier) {
            case SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM -> "Pd1.5";
            case SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM -> "Nb1.0";
            default -> "CAT";
        };
        int catColor = switch (catTier) {
            case SabatierChemicalReactorBlockEntity.CATALYST_PALLADIUM -> GCGuiTheme.AMBER_HOT;
            case SabatierChemicalReactorBlockEntity.CATALYST_NIOBIUM -> GCGuiTheme.CYAN;
            default -> GCGuiTheme.TEXT_MUTED;
        };
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(catLabel), badgeX + 13, badgeY + 5, catColor, 0.72F, 1, 22);

        // Central Catalytic Reaction Core OLED (x=101..120, y=44..68)
        int coreX = this.leftPos + 101;
        int coreY = this.topPos + 44;
        int coreW = 19;
        int coreH = 24;
        GCGuiTheme.drawOledPanel(graphics, coreX, coreY, coreW, coreH, reacting ? GCGuiTheme.AMBER : GCGuiTheme.OLED_BORDER, false);
        float heatRatio = Mth.clamp((float) (temp - SabatierChemicalReactorBlockEntity.AMBIENT_TEMP_C)
                / (float) (SabatierChemicalReactorBlockEntity.MAX_TEMP_C - SabatierChemicalReactorBlockEntity.AMBIENT_TEMP_C), 0.0F, 1.0F);
        int coilColor = lerpThermalColor(heatRatio);

        for (int i = 0; i < 4; i++) {
            int cy = coreY + 3 + i * 5;
            graphics.fill(coreX + 2, cy, coreX + coreW - 2, cy + 2, coilColor);
            if (reacting) {
                int pulseX = coreX + 2 + Math.floorMod(Math.round(animSeconds * 20.0F + i * 3), Math.max(2, coreW - 6));
                graphics.fill(pulseX, cy, pulseX + 3, cy + 2, 0xFFFFF5C0);
            }
        }

        int progFill = Mth.clamp((int) ((float) progress / (float) maxProgress * (coreW - 2)), 0, coreW - 2);
        if (progFill > 0) {
            graphics.fill(coreX + 1, coreY + coreH - 3, coreX + 1 + progFill, coreY + coreH - 1, GCGuiTheme.EMERALD);
        }

        // Thermal gauge bar (x=75, y=75, w=47, h=5)
        int tBarX = this.leftPos + 75;
        int tBarY = this.topPos + 75;
        int tBarW = 47;
        int tBarH = 5;
        GCGuiTheme.drawOledPanel(graphics, tBarX - 1, tBarY - 1, tBarW + 2, tBarH + 2, GCGuiTheme.OLED_BORDER, false);
        int tFill = Mth.clamp((int) (heatRatio * tBarW), 0, tBarW);
        if (tFill > 0) {
            graphics.fillGradient(tBarX, tBarY, tBarX + tFill, tBarY + tBarH, 0xFFFFB74D, 0xFFE64A19);
        }
        int targetTick = tBarX + Mth.clamp((int) ((float) (targetTemp - 20) / (float) (SabatierChemicalReactorBlockEntity.MAX_TEMP_C - 20) * tBarW), 2, tBarW - 2);
        graphics.fill(targetTick, tBarY - 1, targetTick + 1, tBarY + tBarH + 1, GCGuiTheme.TEXT_PRIMARY);

        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(temp + "\u00B0C"), this.leftPos + 98, this.topPos + 84, hot ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED, 0.78F, 1, 46);

        if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("CAT"), this.leftPos + 85, this.topPos + 27, 0xFF8C7A52, 0.72F, 1, 16);
        }
        if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.SOLID_REAGENT_SLOT).isEmpty()) {
            GCGuiTheme.drawScaledText(graphics, this.font, Component.literal("ORE"), this.leftPos + 85, this.topPos + 56, 0xFF7A8598, 0.72F, 1, 16);
        }

        // Bottom obsidian OLED chemical formula bar
        GCGuiTheme.drawOledPanel(graphics, this.leftPos + 8, this.topPos + 97, 160, 12, GCGuiTheme.OLED_BORDER, false);
        String equation = getEquationText(reactionCode);
        int eqColor = reacting ? GCGuiTheme.EMERALD : (reactionCode != 0 ? GCGuiTheme.AMBER_HOT : GCGuiTheme.TEXT_MUTED);
        GCGuiTheme.drawScaledText(graphics, this.font, Component.literal(equation), this.leftPos + 88, this.topPos + 100, eqColor, 0.76F, 1, 152);

        // Hover tooltip strictly on the reactor core OLED (never overlaps slots or REI thermal bar)
        if (mouseIn(mouseX, mouseY, this.leftPos + 101, this.topPos + 44, 19, 24)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Catalytic Sabatier Reactor Bed").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.literal("Bed Temp: " + temp + "°C / " + targetTemp + "°C").withStyle(hot ? ChatFormatting.GREEN : ChatFormatting.YELLOW).getVisualOrderText(),
                    Component.literal("Catalyst: " + (catTier == 2 ? "Palladium (1.5x Speed)" : (catTier == 1 ? "Niobium (1.0x)" : "None"))).withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Cycle: " + equation + " | 110 GJ/t").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.CATALYST_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 76, this.topPos + 22, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Catalyst Slot (Not Consumed)").withStyle(ChatFormatting.GOLD).getVisualOrderText(),
                    Component.literal("Niobium Ingot (1.0x) or Palladium Ingot (1.5x)").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.SOLID_REAGENT_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 76, this.topPos + 51, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Solid Reagent Slot (Optional)").withStyle(ChatFormatting.YELLOW).getVisualOrderText(),
                    Component.literal("Mercury Sulfide Ore + Water -> Sulfuric Acid").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.REAGENT_A_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 29, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Reagent Tank A Input").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert CO2, N2, Xenon, or Water Canister/Bucket").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.REAGENT_B_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 51, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Reagent Tank B Input").withStyle(ChatFormatting.AQUA).getVisualOrderText(),
                    Component.literal("Insert LH2, H2, or LOX Canister/Bucket").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.PRODUCT_A_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 127, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Primary Product Drain").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        } else if (this.menu.itemStorage.slot(SabatierChemicalReactorBlockEntity.PRODUCT_B_CANISTER_SLOT).isEmpty()
                && mouseIn(mouseX, mouseY, this.leftPos + 151, this.topPos + 75, 18, 18)) {
            this.setTooltipForNextRenderPass(List.of(
                    Component.literal("Secondary Product Drain").withStyle(ChatFormatting.GREEN).getVisualOrderText(),
                    Component.literal("Insert Empty Bucket or Fluid Canister").withStyle(ChatFormatting.GRAY).getVisualOrderText()
            ));
        }
    }

    private static int lerpThermalColor(float t) {
        int r = (int) Mth.lerp(t, 68, 255);
        int g = (int) Mth.lerp(t, 76, 152);
        int b = (int) Mth.lerp(t, 90, 36);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    private static String getEquationText(int reactionCode) {
        return switch (reactionCode) {
            case SabatierChemicalReactorBlockEntity.REACTION_METHALOX -> "CO2 + 4H2 -> CH4 + 2H2O";
            case SabatierChemicalReactorBlockEntity.REACTION_HYDRAZINE -> "N2 + 2H2 -> N2H4 (MONO)";
            case SabatierChemicalReactorBlockEntity.REACTION_SULFURIC -> "S + H2O -> H2SO4";
            case SabatierChemicalReactorBlockEntity.REACTION_XENON -> "Xe + LOX -> LXe + O2";
            default -> "STANDBY - INSERT REAGENTS";
        };
    }
}
